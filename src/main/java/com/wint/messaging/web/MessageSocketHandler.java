package com.wint.messaging.web;

import com.wint.messaging.application.MessagingService;
import com.wint.messaging.application.SocketFrames;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataAccessException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * The message socket. Browsers cannot send an Authorization header when opening a WebSocket, and a
 * token in the URL ends up in logs, so the first frame authenticates: {@code {"type":"auth",
 * "token":"<access token>"}}, within {@link #AUTH_DEADLINE}. The socket closes when the token
 * expires (code 4401); the client reconnects with a fresh one, so a revoked session stops
 * listening. Clients send {@code typing} and {@code ping}; every write goes over REST.
 */
@Slf4j
@Component
class MessageSocketHandler extends TextWebSocketHandler {

  static final int MAX_FRAME_BYTES = 16 * 1024;
  static final Duration AUTH_DEADLINE = Duration.ofSeconds(10);
  static final Duration TYPING_INTERVAL = Duration.ofSeconds(2);
  static final CloseStatus UNAUTHENTICATED = new CloseStatus(4401, "Unauthenticated or expired token");

  private static final String USER = "userId";
  private static final String SAFE = "safeSession";
  private static final String LAST_TYPING = "lastTyping";

  private final MessageSocketRegistry registry;
  private final MessagingService messaging;
  private final JwtDecoder jwtDecoder;
  /** Deadlines only (auth, token expiry): a tiny task each, on one virtual thread. */
  private final ScheduledExecutorService timers =
    Executors.newSingleThreadScheduledExecutor(Thread.ofVirtual().name("message-socket-timers").factory());
  private final JsonMapper json;
  private final Clock clock;

  MessageSocketHandler(MessageSocketRegistry registry, MessagingService messaging, JwtDecoder jwtDecoder,
    JsonMapper json, Clock clock) {
    this.registry = registry;
    this.messaging = messaging;
    this.jwtDecoder = jwtDecoder;
    this.json = json;
    this.clock = clock;
  }

  @PreDestroy
  void shutdown() {
    timers.shutdownNow();
  }

  @Override
  public void afterConnectionEstablished(WebSocketSession session) {
    // Client frames are small: auth, typing, ping. Anything bigger is not ours.
    session.setTextMessageSizeLimit(MAX_FRAME_BYTES);
    // Pushes, heartbeats and replies may write at once: the decorator serializes them, and drops
    // a client that stops reading (10 s, 64 kB backlog) instead of piling up memory.
    session.getAttributes().put(SAFE, new ConcurrentWebSocketSessionDecorator(session, 10_000, 64 * 1024));
    timers.schedule(() -> {
      if (userOf(session) == null) {
        MessageSocketRegistry.close(session, UNAUTHENTICATED);
      }
    }, AUTH_DEADLINE.toMillis(), TimeUnit.MILLISECONDS);
  }

  @Override
  protected void handleTextMessage(WebSocketSession session, TextMessage message) throws IOException {
    ClientFrame frame;
    try {
      frame = json.readValue(message.getPayload(), ClientFrame.class);
    } catch (JacksonException ex) {
      reply(session, SocketFrames.Failure.of("socket.bad-frame"));
      return;
    }
    UUID userId = userOf(session);
    if ("auth".equals(frame.type())) {
      authenticate(session, frame.token());
    } else if (userId == null) {
      reply(session, SocketFrames.Failure.of("socket.unauthenticated"));
      MessageSocketRegistry.close(session, UNAUTHENTICATED);
    } else {
      handle(session, userId, frame);
    }
  }

  @Override
  public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
    UUID userId = userOf(session);
    if (userId != null) {
      registry.remove(userId, safe(session));
    }
  }

  private void authenticate(WebSocketSession session, @Nullable String token) throws IOException {
    if (userOf(session) != null) {
      return;
    }
    try {
      Jwt jwt = jwtDecoder.decode(token == null ? "" : token);
      UUID userId = UUID.fromString(jwt.getSubject());
      session.getAttributes().put(USER, userId);
      registry.add(userId, safe(session));
      reply(session, SocketFrames.Ready.now());
      Instant expiry = jwt.getExpiresAt() == null ? clock.instant() : jwt.getExpiresAt();
      long delay = Math.max(0, Duration.between(clock.instant(), expiry).toMillis());
      timers.schedule(() -> MessageSocketRegistry.close(session, UNAUTHENTICATED), delay, TimeUnit.MILLISECONDS);
    } catch (JwtException | IllegalArgumentException ex) {
      reply(session, SocketFrames.Failure.of("socket.unauthenticated"));
      MessageSocketRegistry.close(session, UNAUTHENTICATED);
    }
  }

  private void handle(WebSocketSession session, UUID userId, ClientFrame frame) throws IOException {
    if ("ping".equals(frame.type())) {
      reply(session, new Pong("pong"));
    } else if ("typing".equals(frame.type()) && frame.conversationId() != null && mayType(session)) {
      try {
        messaging.typing(userId, frame.conversationId());
      } catch (DataAccessException ex) {
        log.debug("Typing indicator dropped", ex);
      }
    } else if (!"typing".equals(frame.type())) {
      reply(session, SocketFrames.Failure.of("socket.unknown-frame"));
    }
  }

  /** At most one typing indicator every two seconds per socket, whatever the client sends. */
  private boolean mayType(WebSocketSession session) {
    Instant now = clock.instant();
    Instant last = (Instant) session.getAttributes().get(LAST_TYPING);
    if (last != null && last.plus(TYPING_INTERVAL).isAfter(now)) {
      return false;
    }
    session.getAttributes().put(LAST_TYPING, now);
    return true;
  }

  private void reply(WebSocketSession session, Object frame) throws IOException {
    safe(session).sendMessage(new TextMessage(json.writeValueAsString(frame)));
  }

  private static WebSocketSession safe(WebSocketSession session) {
    Object decorated = session.getAttributes().get(SAFE);
    return decorated instanceof WebSocketSession wrapped ? wrapped : session;
  }

  private static @Nullable UUID userOf(WebSocketSession session) {
    return (UUID) session.getAttributes().get(USER);
  }

  /** What clients send: {@code auth} (with a token), {@code typing} (with a conversation id), {@code ping}. */
  record ClientFrame(String type, @Nullable String token, @Nullable UUID conversationId) {
  }

  record Pong(String type) {
  }
}
