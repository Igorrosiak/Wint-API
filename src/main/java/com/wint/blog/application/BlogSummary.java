package com.wint.blog.application;

import com.wint.blog.domain.Blog;
import java.time.Instant;
import java.util.UUID;

/** Blog listing entry: everything except the article body. */
public record BlogSummary(UUID id, UUID ownerId, String title, String description, String image, Instant publishedAt) {

  static BlogSummary from(Blog blog) {
    return new BlogSummary(
      blog.getId(), blog.getOwnerId(), blog.getTitle(), blog.getDescription(), blog.getImage(), blog.getPublishedAt()
    );
  }
}
