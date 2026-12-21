package com.wint.notification.application;

import com.wint.notification.domain.NotificationType;
import com.wint.user.UserSummary;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * One notification. {@code excerpt} quotes the liked post, the comment or the mention; both it
 * and {@code postId} are null for new followers. {@code commentId} is set for comments, and for
 * mentions made in a comment.
 */
public record NotificationView(
  UUID id, NotificationType type, UserSummary actor, @Nullable UUID postId, @Nullable UUID commentId,
  @Nullable String excerpt,
  Instant createdAt, boolean read
) {
}
