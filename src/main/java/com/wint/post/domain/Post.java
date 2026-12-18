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
@Table(name = "posts")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Post extends BaseEntity {

  public static final int MAX_LENGTH = 3_000;

  @Column(name = "author_id", nullable = false, updatable = false)
  private UUID authorId;

  @Column(nullable = false, length = MAX_LENGTH)
  private String content;

  @Column(name = "edited_at")
  private @Nullable Instant editedAt;

  /** Maintained by a database trigger on post_likes: never written by JPA. */
  @Column(name = "like_count", insertable = false, updatable = false)
  private int likeCount;

  /** Maintained by a database trigger on comments: never written by JPA. */
  @Column(name = "comment_count", insertable = false, updatable = false)
  private int commentCount;

  public static Post publish(UUID authorId, String content) {
    Post post = new Post();
    post.authorId = authorId;
    post.content = content;
    return post;
  }

  public void edit(String newContent, Instant now) {
    if (!newContent.equals(content)) {
      content = newContent;
      editedAt = now;
    }
  }

  public boolean isAuthoredBy(UUID userId) {
    return authorId.equals(userId);
  }
}
