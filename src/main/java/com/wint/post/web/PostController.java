package com.wint.post.web;

import com.wint.moderation.ReportRequest;
import com.wint.post.application.LikeState;
import com.wint.post.application.PostModeration;
import com.wint.post.application.PostRequest;
import com.wint.post.application.PostService;
import com.wint.post.application.PostView;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import com.wint.shared.security.CurrentUserId;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class PostController {

  private final PostService postService;
  private final PostModeration moderation;

  @GetMapping("/api/v1/feed")
  CursorPage<PostView> feed(@CurrentUserId UUID readerId,
    @RequestParam(required = false) @Nullable String cursor,
    @RequestParam(required = false) @Nullable Integer limit) {
    return postService.feed(readerId, CursorRequest.of(cursor, limit));
  }

  @GetMapping("/api/v1/posts")
  CursorPage<PostView> explore(@CurrentUserId(required = false) @Nullable UUID readerId,
    @RequestParam(required = false) @Nullable String cursor,
    @RequestParam(required = false) @Nullable Integer limit) {
    return postService.explore(readerId, CursorRequest.of(cursor, limit));
  }

  @GetMapping("/api/v1/users/{userId}/posts")
  CursorPage<PostView> byAuthor(@PathVariable UUID userId,
    @CurrentUserId(required = false) @Nullable UUID readerId,
    @RequestParam(required = false) @Nullable String cursor,
    @RequestParam(required = false) @Nullable Integer limit) {
    return postService.byAuthor(userId, readerId, CursorRequest.of(cursor, limit));
  }

  @GetMapping("/api/v1/posts/{id}")
  PostView get(@PathVariable UUID id, @CurrentUserId(required = false) @Nullable UUID readerId) {
    return postService.get(id, readerId);
  }

  @PostMapping("/api/v1/posts")
  @ResponseStatus(HttpStatus.CREATED)
  PostView publish(@CurrentUserId UUID userId, @RequestBody @Valid PostRequest request) {
    return postService.publish(userId, request);
  }

  @PutMapping("/api/v1/posts/{id}")
  PostView edit(@PathVariable UUID id, @CurrentUserId UUID userId, @RequestBody @Valid PostRequest request) {
    return postService.edit(id, userId, request);
  }

  @DeleteMapping("/api/v1/posts/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void delete(@PathVariable UUID id, @CurrentUserId UUID userId) {
    postService.delete(id, userId);
  }

  @PutMapping("/api/v1/posts/{id}/like")
  LikeState like(@PathVariable UUID id, @CurrentUserId UUID userId) {
    return postService.like(id, userId);
  }

  @DeleteMapping("/api/v1/posts/{id}/like")
  LikeState unlike(@PathVariable UUID id, @CurrentUserId UUID userId) {
    return postService.unlike(id, userId);
  }

  /** 202 whether or not the user had already reported the post. */
  @PostMapping("/api/v1/posts/{id}/report")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void report(@PathVariable UUID id, @CurrentUserId UUID userId, @RequestBody @Valid ReportRequest request) {
    moderation.reportPost(id, userId, request);
  }
}
