package com.wint.messaging.application;

import com.wint.messaging.domain.MessageRepository;
import com.wint.shared.pubsub.PubSub;
import java.util.List;
import java.util.UUID;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.Nullable;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Live delivery of messages, typing and read receipts to the members' sockets on every instance.
 * Published inside the sending transaction, so nothing that rolled back is announced. A new
 * message travels as its id only (PostgreSQL NOTIFY carries at most 8 kB); the instances where a
 * member is connected load it, the others do nothing.
 */
@Slf4j
@Component
public class MessageRelay {

  static final String CHANNEL = "wint_messages";

  private final PubSub pubSub;
  private final MessageSockets sockets;
  private final MessageRepository messages;
  private final JsonMapper json;

  public MessageRelay(PubSub pubSub, MessageSockets sockets, MessageRepository messages, JsonMapper json) {
    this.pubSub = pubSub;
    this.sockets = sockets;
    this.messages = messages;
    this.json = json;
    pubSub.subscribe(CHANNEL, this::receive);
  }

  void message(List<UUID> to, UUID messageId) {
    publish(new Envelope(to, null, messageId));
  }

  void frame(List<UUID> to, Object frame) {
    publish(new Envelope(to, json.writeValueAsString(frame), null));
  }

  void receive(String payload) {
    try {
      Envelope envelope = json.readValue(payload, Envelope.class);
      List<UUID> here = envelope.to().stream().filter(sockets.connectedUsers()::contains).toList();
      if (here.isEmpty()) {
        return;
      }
      String frame = envelope.frame() != null ? envelope.frame() : loadMessage(envelope.messageId());
      if (frame != null) {
        here.forEach(userId -> sockets.send(userId, frame));
      }
    } catch (JacksonException | DataAccessException ex) {
      log.warn("Could not deliver a message frame", ex);
    }
  }

  private @Nullable String loadMessage(@Nullable UUID messageId) {
    return messageId == null ? null : messages.findById(messageId)
      .map(found -> json.writeValueAsString(SocketFrames.NewMessage.of(MessageView.of(found))))
      .orElse(null);
  }

  private void publish(Envelope envelope) {
    pubSub.publish(CHANNEL, json.writeValueAsString(envelope));
  }

  /** Either a ready frame, or the id of a message to load and send. */
  record Envelope(List<UUID> to, @Nullable String frame, @Nullable UUID messageId) {
  }
}
