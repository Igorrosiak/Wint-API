package com.wint.notification.infrastructure;

import com.wint.notification.application.LiveMessage;
import com.wint.notification.application.LiveRelay;
import com.wint.shared.pubsub.PubSub;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Hands every live message, from whichever instance sent it, to this instance's relay. */
@Slf4j
@Component
class LiveSubscriber {

  LiveSubscriber(PubSub pubSub, LiveRelay relay, JsonMapper json) {
    pubSub.subscribe(PostgresLiveBroadcast.CHANNEL, payload -> {
      try {
        relay.receive(json.readValue(payload, LiveMessage.class));
      } catch (JacksonException | DataAccessException ex) {
        // One bad message (or a failed follower lookup) loses that message only.
        log.warn("Could not deliver live message", ex);
      }
    });
  }
}
