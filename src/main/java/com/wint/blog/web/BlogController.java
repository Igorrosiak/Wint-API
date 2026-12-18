package com.wint.blog.web;

import com.wint.blog.application.BlogRequest;
import com.wint.blog.application.BlogResponse;
import com.wint.blog.application.BlogService;
import com.wint.blog.application.BlogSummary;
import com.wint.shared.security.CurrentUserId;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class BlogController {

  private final BlogService blogService;

  @GetMapping("/api/v1/users/{userId}/blogs")
  List<BlogSummary> listByUser(@PathVariable UUID userId) {
    return blogService.listByOwner(userId);
  }

  @GetMapping("/api/v1/blogs/{id}")
  BlogResponse get(@PathVariable UUID id) {
    return blogService.get(id);
  }

  @PostMapping("/api/v1/blogs")
  @ResponseStatus(HttpStatus.CREATED)
  BlogResponse publish(@CurrentUserId UUID userId, @RequestBody @Valid BlogRequest request) {
    return blogService.publish(userId, request);
  }

  @PutMapping("/api/v1/blogs/{id}")
  BlogResponse edit(@PathVariable UUID id, @CurrentUserId UUID userId, @RequestBody @Valid BlogRequest request) {
    return blogService.edit(id, userId, request);
  }

  @DeleteMapping("/api/v1/blogs/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void delete(@PathVariable UUID id, @CurrentUserId UUID userId) {
    blogService.delete(id, userId);
  }
}
