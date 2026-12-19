package com.wint.blog.application;

import com.wint.blog.domain.Blog;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record BlogResponse(
  UUID id,
  UUID ownerId,
  String title,
  String description,
  String content,
  @Nullable String image,
  Instant publishedAt
) {

  static BlogResponse from(Blog blog) {
    return new BlogResponse(
      blog.getId(), blog.getOwnerId(), blog.getTitle(), blog.getDescription(),
      blog.getContent(), blog.getImage(), blog.getPublishedAt()
    );
  }
}
