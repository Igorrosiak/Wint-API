package com.wint.post.application;

import com.wint.user.UserSummary;
import java.time.Instant;
import java.util.UUID;

/**
 * A comment as the reader sees it.
 *
 * @param underReview hidden while its reports are reviewed; only its author still gets it
 */
public record CommentView(
  UUID id,
  UUID postId,
  UserSummary author,
  String content,
  Instant createdAt,
  boolean underReview
) {
}
