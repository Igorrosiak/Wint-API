package com.wint.moderation.web;

import com.wint.moderation.application.BlockService;
import com.wint.moderation.application.BlockStatus;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import com.wint.shared.security.CurrentUserId;
import com.wint.user.UserSummary;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class BlockController {

  private final BlockService blocks;

  /** Idempotent, like follow. */
  @PutMapping("/api/v1/users/me/blocks/{userId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void block(@PathVariable UUID userId, @CurrentUserId UUID currentUserId) {
    blocks.block(currentUserId, userId);
  }

  @DeleteMapping("/api/v1/users/me/blocks/{userId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void unblock(@PathVariable UUID userId, @CurrentUserId UUID currentUserId) {
    blocks.unblock(currentUserId, userId);
  }

  @GetMapping("/api/v1/users/me/blocks/{userId}")
  BlockStatus status(@PathVariable UUID userId, @CurrentUserId UUID currentUserId) {
    return blocks.status(currentUserId, userId);
  }

  /** Only the people you blocked; who blocked you is never revealed. */
  @GetMapping("/api/v1/users/me/blocks")
  CursorPage<UserSummary> blocked(@CurrentUserId UUID currentUserId,
    @RequestParam(required = false) @Nullable String cursor,
    @RequestParam(required = false) @Nullable Integer limit) {
    return blocks.blocked(currentUserId, CursorRequest.of(cursor, limit));
  }
}
