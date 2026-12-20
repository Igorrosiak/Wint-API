package com.wint.notification.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

/**
 * Read model of a notification. Rows are written only through
 * {@link NotificationRepository#insertOnce}, which keeps them unique, and marked read in bulk; the
 * entity has no setters.
 */
@Getter
@Entity
@Table(name = "notifications")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Notification {

  @Id
  private UUID id;

  @Column(name = "recipient_id")
  private UUID recipientId;

  @Column(name = "actor_id")
  private UUID actorId;

  @Enumerated(EnumType.STRING)
  private NotificationType type;

  @Column(name = "post_id")
  private @Nullable UUID postId;

  @Column(name = "comment_id")
  private @Nullable UUID commentId;

  private @Nullable String excerpt;

  @Column(name = "created_at")
  private Instant createdAt;

  @Column(name = "read_at")
  private @Nullable Instant readAt;

  public boolean isRead() {
    return readAt != null;
  }
}
