package com.wint.messaging.application;

import com.wint.messaging.domain.Message;
import java.time.Instant;
import java.util.UUID;

public record MessageView(UUID id, UUID conversationId, UUID senderId, String body, Instant createdAt) {

  static MessageView of(Message message) {
    return new MessageView(message.getId(), message.getConversationId(), message.getSenderId(), message.getBody(),
      message.getCreatedAt());
  }
}
