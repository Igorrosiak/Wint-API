package com.wint.messaging.domain;

import com.wint.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

/** The one conversation between two members. Its members are stored in id order. */
@Getter
@Entity
@Table(name = "conversations")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Conversation extends BaseEntity {

  @Column(name = "user_low", nullable = false, updatable = false)
  private UUID userLow;

  @Column(name = "user_high", nullable = false, updatable = false)
  private UUID userHigh;

  @Column(name = "last_message_id")
  private @Nullable UUID lastMessageId;

  public static Conversation between(UUID one, UUID other) {
    if (one.equals(other)) {
      throw new IllegalArgumentException("A conversation needs two different members");
    }
    UUID[] pair = ordered(one, other);
    Conversation conversation = new Conversation();
    conversation.userLow = pair[0];
    conversation.userHigh = pair[1];
    return conversation;
  }

  public boolean includes(UUID userId) {
    return userLow.equals(userId) || userHigh.equals(userId);
  }

  /** The member who is not {@code userId}. */
  public UUID otherThan(UUID userId) {
    return userLow.equals(userId) ? userHigh : userLow;
  }

  /**
   * The pair in stored order. PostgreSQL compares uuids as unsigned bytes; {@link UUID#compareTo}
   * compares signed longs and disagrees for some pairs, which would break {@code ck_conversations_order}.
   */
  public static UUID[] ordered(UUID one, UUID other) {
    int byMost = Long.compareUnsigned(one.getMostSignificantBits(), other.getMostSignificantBits());
    int order = byMost != 0 ? byMost
      : Long.compareUnsigned(one.getLeastSignificantBits(), other.getLeastSignificantBits());
    return order < 0 ? new UUID[] {one, other} : new UUID[] {other, one};
  }
}
