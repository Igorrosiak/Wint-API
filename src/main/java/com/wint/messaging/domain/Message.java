package com.wint.messaging.domain;

import com.wint.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "messages")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Message extends BaseEntity {

  public static final int MAX_LENGTH = 2_000;

  @Column(name = "conversation_id", nullable = false, updatable = false)
  private UUID conversationId;

  @Column(name = "sender_id", nullable = false, updatable = false)
  private UUID senderId;

  @Column(nullable = false, updatable = false, length = MAX_LENGTH)
  private String body;

  public static Message write(UUID conversationId, UUID senderId, String body) {
    Message message = new Message();
    message.conversationId = conversationId;
    message.senderId = senderId;
    message.body = body;
    return message;
  }
}
