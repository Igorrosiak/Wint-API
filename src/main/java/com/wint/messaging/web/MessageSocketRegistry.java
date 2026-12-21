package com.wint.messaging.web;

import com.wint.messaging.application.MessageSockets;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.io.IOException;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.PingMessage;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketMessage;
import org.springframework.web.socket.WebSocketSession;

/** The authenticated message sockets of this instance, by user. At most five per user (tabs). */
@Slf4j
@Component
class MessageSocketRegistry implements MessageSockets {

  static final int MAX_SOCKETS_PER_USER = 5;

  private final Map<UUID, Deque<WebSocketSession>> sockets = new ConcurrentHashMap<>();

  MessageSocketRegistry(MeterRegistry meters) {
    Gauge.builder("wint.messages.sockets", sockets, all -> all.values().stream().mapToInt(Deque::size).sum())
      .description("Open message sockets")
      .register(meters);
  }

  /** {@code session} must already be safe to write from several threads. */
  void add(UUID userId, WebSocketSession session) {
    // Inside compute, so closing the last old socket (a page reload) cannot drop the deque being added to.
    Deque<WebSocketSession> mine = sockets.compute(userId, (id, open) -> {
      Deque<WebSocketSession> all = open == null ? new ConcurrentLinkedDeque<>() : open;
      all.addLast(session);
      return all;
    });
    while (mine.size() > MAX_SOCKETS_PER_USER) {
      WebSocketSession oldest = mine.pollFirst();
      if (oldest != null) {
        close(oldest, CloseStatus.POLICY_VIOLATION.withReason("Too many sockets"));
      }
    }
  }

  void remove(UUID userId, WebSocketSession session) {
    sockets.computeIfPresent(userId, (id, mine) -> {
      mine.remove(session);
      return mine.isEmpty() ? null : mine;
    });
  }

  @Override
  public void send(UUID userId, String frame) {
    Deque<WebSocketSession> mine = sockets.get(userId);
    if (mine != null) {
      mine.forEach(session -> write(userId, session, new TextMessage(frame)));
    }
  }

  @Override
  public Set<UUID> connectedUsers() {
    return Set.copyOf(sockets.keySet());
  }

  /** A ping every 25 s keeps proxies and load balancers from closing quiet sockets. */
  @Scheduled(fixedRate = 25_000)
  void heartbeat() {
    sockets.forEach((userId, mine) -> mine.forEach(session -> write(userId, session, new PingMessage())));
  }

  private void write(UUID userId, WebSocketSession session, WebSocketMessage<?> message) {
    try {
      session.sendMessage(message);
    } catch (IOException | IllegalStateException ex) {
      log.debug("Dropping closed message socket of {}", userId);
      remove(userId, session);
    }
  }

  static void close(WebSocketSession session, CloseStatus status) {
    try {
      session.close(status);
    } catch (IOException ex) {
      log.debug("Socket already gone", ex);
    }
  }
}
