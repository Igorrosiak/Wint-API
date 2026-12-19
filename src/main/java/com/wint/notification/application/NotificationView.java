package com.wint.notification.application;

import com.wint.notification.domain.NotificationType;
import com.wint.user.UserSummary;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * One notification. {@code excerpt} quotes the liked post or the comment; both it and
 * {@code postId} are null for new followers.
 */
public record NotificationView(
  UUID id, NotificationType type, UserSummary actor, @Nullable UUID postId, @Nullable String excerpt,
  Instant createdAt, boolean read
) {
}
