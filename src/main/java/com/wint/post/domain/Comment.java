package com.wint.post.domain;

import com.wint.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Getter
@Entity
@Table(name = "comments")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Comment extends BaseEntity {

  public static final int MAX_LENGTH = 1_000;

  @Column(name = "post_id", nullable = false, updatable = false)
  private UUID postId;

  @Column(name = "author_id", nullable = false, updatable = false)
  private UUID authorId;

  @Column(nullable = false, length = MAX_LENGTH)
  private String content;

  /** Since when reports keep it out of sight, waiting for a moderator; its author still sees it. */
  @Column(name = "hidden_at")
  private @Nullable Instant hiddenAt;

  public static Comment write(UUID postId, UUID authorId, String content) {
    Comment comment = new Comment();
    comment.postId = postId;
    comment.authorId = authorId;
    comment.content = content;
    return comment;
  }

  /** Idempotent: hidden twice, it keeps the first moment. */
  public void setHidden(boolean hidden, Instant now) {
    if (!hidden) {
      hiddenAt = null;
    } else if (hiddenAt == null) {
      hiddenAt = now;
    }
  }

  public boolean isHiddenFrom(@Nullable UUID readerId) {
    return hiddenAt != null && !authorId.equals(readerId);
  }

  public boolean isAuthoredBy(UUID userId) {
    return authorId.equals(userId);
  }
}
