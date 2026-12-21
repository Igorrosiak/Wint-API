package com.wint.post.application;

import com.wint.user.UserSummary;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** A post as the reader sees it: counters, and whether the signed-in reader liked it. */
public record PostView(
  UUID id,
  UserSummary author,
  String content,
  Instant createdAt,
  @Nullable Instant editedAt,
  int likeCount,
  int commentCount,
  boolean likedByMe,
  /** Hidden from everyone but its author, who is the only one to get it, while reports are reviewed. */
  boolean underReview
) {
}
