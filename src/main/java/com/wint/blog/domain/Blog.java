package com.wint.blog.domain;

import com.wint.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "blogs")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Blog extends BaseEntity {

  @Column(name = "user_id", nullable = false, updatable = false)
  private UUID ownerId;

  @Column(nullable = false, length = 160)
  private String title;

  @Column(nullable = false, length = 500)
  private String description;

  @Column(nullable = false, columnDefinition = "text")
  private String content;

  @Column(length = 2048)
  private String image;

  @Column(name = "published_at", nullable = false, updatable = false)
  private Instant publishedAt;

  public static Blog publish(UUID ownerId, BlogContent content, Instant now) {
    Blog blog = new Blog();
    blog.ownerId = ownerId;
    blog.publishedAt = now;
    blog.edit(content);
    return blog;
  }

  public void edit(BlogContent content) {
    this.title = content.title();
    this.description = content.description();
    this.content = content.content();
    this.image = content.image();
  }
}
