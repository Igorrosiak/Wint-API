package com.wint.notification.web;

import com.wint.notification.application.LiveConnections;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.io.IOException;
import java.time.Duration;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedDeque;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.MediaType;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Live connections of this instance, one Server-Sent Events stream per open tab.
 *
 * <p>Streams end after {@link #STREAM_LIFETIME}, the access token's lifetime: the client
 * reconnects with a fresh token, so a revoked session cannot keep listening. Events reach every
 * instance through {@code LiveRelay}; this class only knows its own connections (ADR-0009).
 */
@Slf4j
@Component
class SseLiveEvents implements LiveConnections {

  static final Duration STREAM_LIFETIME = Duration.ofMinutes(15);
  static final int MAX_STREAMS_PER_USER = 5;

  private final Map<UUID, Deque<SseEmitter>> streams = new ConcurrentHashMap<>();

  SseLiveEvents(MeterRegistry meters) {
    Gauge.builder("wint.live.connections", streams, all -> all.values().stream().mapToInt(Deque::size).sum())
      .description("Open live event streams")
      .register(meters);
  }

  SseEmitter connect(UUID userId) {
    SseEmitter emitter = new SseEmitter(STREAM_LIFETIME.toMillis());
    Deque<SseEmitter> mine = streams.computeIfAbsent(userId, id -> new ConcurrentLinkedDeque<>());
    mine.addLast(emitter);
    while (mine.size() > MAX_STREAMS_PER_USER) {
      SseEmitter oldest = mine.pollFirst();
      if (oldest != null) {
        oldest.complete();
      }
    }
    emitter.onCompletion(() -> remove(userId, emitter));
    emitter.onTimeout(emitter::complete);
    emitter.onError(error -> remove(userId, emitter));
    deliver(userId, emitter, SseEmitter.event().name("ready").data("{}", MediaType.APPLICATION_JSON));
    return emitter;
  }

  @Override
  public void deliver(UUID userId, String event, String json) {
    Deque<SseEmitter> mine = streams.get(userId);
    if (mine != null) {
      mine.forEach(emitter -> deliver(userId, emitter, SseEmitter.event().name(event)
        .data(json, MediaType.APPLICATION_JSON)));
    }
  }

  @Override
  public Set<UUID> connectedUsers() {
    return Set.copyOf(streams.keySet());
  }

  /** A comment line every 25 s keeps proxies and load balancers from closing idle streams. */
  @Scheduled(fixedRate = 25_000)
  void heartbeat() {
    streams.forEach((userId, mine) ->
      mine.forEach(emitter -> deliver(userId, emitter, SseEmitter.event().comment(""))));
  }

  private void deliver(UUID userId, SseEmitter emitter, SseEmitter.SseEventBuilder event) {
    // One emitter must not be written by two threads at once (a push and the heartbeat).
    synchronized (emitter) {
      try {
        emitter.send(event);
      } catch (IOException | IllegalStateException ex) {
        log.debug("Dropping closed live stream of {}", userId);
        remove(userId, emitter);
      }
    }
  }

  private void remove(UUID userId, SseEmitter emitter) {
    streams.computeIfPresent(userId, (id, mine) -> {
      mine.remove(emitter);
      return mine.isEmpty() ? null : mine;
    });
  }
}
