package com.wint.blog.application;

import com.wint.blog.domain.BlogContent;
import com.wint.shared.validation.WebUrls;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record BlogRequest(
  @NotBlank @Size(max = 160) String title,
  @NotBlank @Size(max = 500) String description,
  @NotBlank @Size(max = 100_000) String content,
  @URL(regexp = WebUrls.HTTPS) @Size(max = 2048) String image
) {

  BlogContent toContent() {
    return new BlogContent(title, description, content, image);
  }
}
