package com.wint.notification.domain;

import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record NewNotification(
  UUID id, UUID recipientId, UUID actorId, NotificationType type,
  @Nullable UUID postId, @Nullable UUID commentId, @Nullable String excerpt, Instant createdAt
) {
}
