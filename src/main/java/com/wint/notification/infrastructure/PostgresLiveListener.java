package com.wint.notification.infrastructure;

import com.wint.notification.application.LiveMessage;
import com.wint.notification.application.LiveRelay;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import javax.sql.DataSource;
import lombok.extern.slf4j.Slf4j;
import org.postgresql.PGConnection;
import org.postgresql.PGNotification;
import org.springframework.context.SmartLifecycle;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Listens on the live channel with one dedicated connection and hands each message to the relay.
 * Reconnects after a failure: messages sent while disconnected are lost, which live events
 * tolerate (the client reloads its data when its stream reconnects).
 */
@Slf4j
@Component
class PostgresLiveListener implements SmartLifecycle {

  private static final int POLL_MILLIS = 5_000;
  private static final Duration RETRY = Duration.ofSeconds(2);

  private final DataSource dataSource;
  private final LiveRelay relay;
  private final JsonMapper json;
  private volatile boolean running;
  private Thread worker;

  PostgresLiveListener(DataSource dataSource, LiveRelay relay, JsonMapper json) {
    this.dataSource = dataSource;
    this.relay = relay;
    this.json = json;
  }

  @Override
  public void start() {
    running = true;
    worker = Thread.ofVirtual().name("live-listener").start(this::listenUntilStopped);
  }

  @Override
  public void stop() {
    running = false;
    worker.interrupt();
  }

  @Override
  public boolean isRunning() {
    return running;
  }

  private void listenUntilStopped() {
    while (running) {
      try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
        connection.setAutoCommit(true);
        statement.execute("listen " + PostgresLiveBroadcast.CHANNEL);
        PGConnection postgres = connection.unwrap(PGConnection.class);
        while (running) {
          dispatch(postgres.getNotifications(POLL_MILLIS));
        }
      } catch (SQLException ex) {
        if (running) {
          log.warn("Live listener lost its connection, retrying in {}", RETRY, ex);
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
      try {
        relay.receive(json.readValue(notification.getParameter(), LiveMessage.class));
      } catch (JacksonException | DataAccessException ex) {
        // One bad message (or a failed follower lookup) must not stop the listener.
        log.warn("Could not deliver live message", ex);
      }
    }
  }

  private void pause() {
    try {
      Thread.sleep(RETRY);
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
    }
  }
}
