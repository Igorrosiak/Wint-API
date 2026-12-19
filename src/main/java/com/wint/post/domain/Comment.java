package com.wint.post.domain;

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

  public static Comment write(UUID postId, UUID authorId, String content) {
    Comment comment = new Comment();
    comment.postId = postId;
    comment.authorId = authorId;
    comment.content = content;
    return comment;
  }

  public boolean isAuthoredBy(UUID userId) {
    return authorId.equals(userId);
  }
}
