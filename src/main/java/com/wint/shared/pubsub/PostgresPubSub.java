package com.wint.shared.pubsub;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;
import java.util.regex.Pattern;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.postgresql.PGConnection;
import org.postgresql.PGNotification;
import org.springframework.context.SmartLifecycle;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * {@link PubSub} over PostgreSQL LISTEN/NOTIFY, which every instance already talks to (ADR-0009).
 * One dedicated connection listens to every subscribed channel and reconnects after a failure.
 * Each channel's handler runs on its own single virtual thread: in order, and a slow or failing
 * handler holds back neither the listener nor the other channels. It can be stopped and started
 * again (Spring pauses idle test contexts that way): each start gets fresh threads.
 */
@Slf4j
@Component
class PostgresPubSub implements PubSub, SmartLifecycle {

  private static final Pattern CHANNEL = Pattern.compile("^[a-z_]{1,40}$");
  private static final int POLL_MILLIS = 5_000;
  private static final Duration RETRY = Duration.ofSeconds(2);

  private final DataSource dataSource;
  private final JdbcTemplate jdbc;
  private final Map<String, Consumer<String>> handlers = new ConcurrentHashMap<>();
  private volatile Map<String, ExecutorService> executors = Map.of();
  private volatile boolean running;
  private Thread worker;

  PostgresPubSub(DataSource dataSource, JdbcTemplate jdbc) {
    this.dataSource = dataSource;
    this.jdbc = jdbc;
  }

  @Override
  public void publish(String channel, String payload) {
    if (payload.getBytes(StandardCharsets.UTF_8).length > MAX_PAYLOAD_BYTES) {
      throw new IllegalArgumentException("Payload over " + MAX_PAYLOAD_BYTES + " bytes on " + channel);
    }
    jdbc.query("select pg_notify(?, ?)", rows -> null, valid(channel), payload);
  }

  @Override
  public void subscribe(String channel, Consumer<String> handler) {
    if (running) {
      throw new IllegalStateException("Subscribe during startup, before the listener starts");
    }
    handlers.put(valid(channel), handler);
  }

  @Override
  public void start() {
    Map<String, ExecutorService> fresh = new ConcurrentHashMap<>();
    handlers.keySet().forEach(channel -> fresh.put(channel,
      Executors.newSingleThreadExecutor(Thread.ofVirtual().name("pubsub-" + channel).factory())));
    executors = fresh;
    running = true;
    worker = Thread.ofVirtual().name("pubsub-listener").start(this::listenUntilStopped);
  }

  @Override
  public void stop() {
    running = false;
    worker.interrupt();
    executors.values().forEach(ExecutorService::shutdown);
  }

  @Override
  public boolean isRunning() {
    return running;
  }

  private void listenUntilStopped() {
    while (running) {
      try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
        connection.setAutoCommit(true);
        for (String channel : handlers.keySet()) {
          statement.execute("listen " + channel);
        }
        PGConnection postgres = connection.unwrap(PGConnection.class);
        while (running) {
          dispatch(postgres.getNotifications(POLL_MILLIS));
        }
      } catch (SQLException ex) {
        if (running) {
          log.warn("Pub/sub listener lost its connection, retrying in {}", RETRY, ex);
          pause();
        }
      }
    }
  }

  private void dispatch(PGNotification[] notifications) {
    if (notifications == null) {
      return;
    }
    for (PGNotification notification : notifications) {
      Consumer<String> handler = handlers.get(notification.getName());
      ExecutorService executor = executors.get(notification.getName());
      if (handler != null && executor != null && running) {
        String payload = notification.getParameter();
        try {
          executor.execute(() -> handler.accept(payload));
        } catch (RejectedExecutionException ex) {
          log.debug("Notification on {} dropped while stopping", notification.getName());
        }
      }
    }
  }

  private static String valid(String channel) {
    if (!CHANNEL.matcher(channel).matches()) {
      throw new IllegalArgumentException("Invalid channel name: " + channel);
    }
    return channel;
  }

  private void pause() {
    try {
      Thread.sleep(RETRY);
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
    }
  }
}
