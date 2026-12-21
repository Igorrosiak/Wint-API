package com.wint.post.domain;

import com.wint.shared.persistence.BaseEntity;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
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

  /** Since when reports keep it out of sight, waiting for a moderator; its author still sees it. */
  @Column(name = "hidden_at")
  private @Nullable Instant hiddenAt;

  /** Maintained by a database trigger on post_likes: never written by JPA. */
  @Column(name = "like_count", insertable = false, updatable = false)
  private int likeCount;

  /** Maintained by a database trigger on comments: never written by JPA. */
  @Column(name = "comment_count", insertable = false, updatable = false)
  private int commentCount;

  /** Read from the content on every write, so a post's tags never drift from its text. */
  @Getter(AccessLevel.NONE)
  @ElementCollection
  @CollectionTable(name = "post_hashtags", joinColumns = @JoinColumn(name = "post_id"))
  @Column(name = "tag", length = PostText.MAX_HASHTAG_LENGTH)
  private Set<String> hashtags = new HashSet<>();

  public static Post publish(UUID authorId, String content) {
    Post post = new Post();
    post.authorId = authorId;
    post.content = content;
    post.hashtags.addAll(PostText.hashtags(content));
    return post;
  }

  public void edit(String newContent, Instant now) {
    if (!newContent.equals(content)) {
      content = newContent;
      editedAt = now;
      // retainAll + addAll, not clear + addAll: unchanged tags keep their row, and their created_at.
      Set<String> tags = PostText.hashtags(newContent);
      hashtags.retainAll(tags);
      hashtags.addAll(tags);
    }
  }

  public Set<String> getHashtags() {
    return Collections.unmodifiableSet(hashtags);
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
