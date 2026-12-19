package com.wint.post.web;

import com.wint.moderation.ReportRequest;
import com.wint.post.application.CommentRequest;
import com.wint.post.application.CommentService;
import com.wint.post.application.CommentView;
import com.wint.post.application.PostModeration;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class CommentController {

  private final CommentService commentService;
  private final PostModeration moderation;

  @GetMapping("/api/v1/posts/{postId}/comments")
  CursorPage<CommentView> list(@PathVariable UUID postId,
    @CurrentUserId(required = false) @Nullable UUID readerId,
    @RequestParam(required = false) @Nullable String cursor,
    @RequestParam(required = false) @Nullable Integer limit) {
    return commentService.list(postId, readerId, CursorRequest.of(cursor, limit));
  }

  @PostMapping("/api/v1/posts/{postId}/comments")
  @ResponseStatus(HttpStatus.CREATED)
  CommentView add(@PathVariable UUID postId, @CurrentUserId UUID userId,
    @RequestBody @Valid CommentRequest request) {
    return commentService.add(postId, userId, request);
  }

  @DeleteMapping("/api/v1/comments/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void delete(@PathVariable UUID id, @CurrentUserId UUID userId) {
    commentService.delete(id, userId);
  }

  @PostMapping("/api/v1/comments/{id}/report")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void report(@PathVariable UUID id, @CurrentUserId UUID userId, @RequestBody @Valid ReportRequest request) {
    moderation.reportComment(id, userId, request);
  }
}
