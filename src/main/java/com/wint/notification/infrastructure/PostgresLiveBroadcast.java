package com.wint.notification.infrastructure;

import com.wint.notification.application.LiveBroadcast;
import com.wint.notification.application.LiveMessage;
import com.wint.shared.pubsub.PubSub;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/**
 * Broadcasts live messages over the shared {@link PubSub} (PostgreSQL NOTIFY). Sent inside a
 * transaction, a message goes out only if and when it commits, so no instance announces what was
 * rolled back. {@link LiveSubscriber} is the receiving end.
 */
@Component
@RequiredArgsConstructor
class PostgresLiveBroadcast implements LiveBroadcast {

  static final String CHANNEL = "wint_live";

  private final PubSub pubSub;
  private final JsonMapper json;

  @Override
  public void publish(LiveMessage message) {
    pubSub.publish(CHANNEL, json.writeValueAsString(message));
  }
}
