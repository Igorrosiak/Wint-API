package com.wint.network.web;

import com.wint.network.application.FollowStats;
import com.wint.network.application.NetworkService;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import com.wint.shared.security.CurrentUserId;
import com.wint.user.UserSummary;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
class NetworkController {

  private static final int MAX_SUGGESTIONS = 20;

  private final NetworkService networkService;

  @PutMapping("/me/following/{userId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void follow(@CurrentUserId UUID currentUserId, @PathVariable UUID userId) {
    networkService.follow(currentUserId, userId);
  }

  @DeleteMapping("/me/following/{userId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void unfollow(@CurrentUserId UUID currentUserId, @PathVariable UUID userId) {
    networkService.unfollow(currentUserId, userId);
  }

  @GetMapping("/me/suggestions")
  List<UserSummary> suggestions(@CurrentUserId UUID currentUserId,
    @RequestParam(defaultValue = "5") int limit) {
    return networkService.suggestions(currentUserId, Math.clamp(limit, 1, MAX_SUGGESTIONS));
  }

  @GetMapping("/{userId}/follow-stats")
  FollowStats stats(@PathVariable UUID userId, @CurrentUserId(required = false) @Nullable UUID currentUserId) {
    return networkService.stats(userId, currentUserId);
  }

  @GetMapping("/{userId}/followers")
  CursorPage<UserSummary> followers(@PathVariable UUID userId,
    @RequestParam(required = false) @Nullable String cursor,
    @RequestParam(required = false) @Nullable Integer limit) {
    return networkService.followers(userId, CursorRequest.of(cursor, limit));
  }

  @GetMapping("/{userId}/following")
  CursorPage<UserSummary> following(@PathVariable UUID userId,
    @RequestParam(required = false) @Nullable String cursor,
    @RequestParam(required = false) @Nullable Integer limit) {
    return networkService.following(userId, CursorRequest.of(cursor, limit));
  }
}
