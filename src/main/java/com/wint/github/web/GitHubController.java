package com.wint.github.web;

import com.wint.github.application.GitHubOverview;
import com.wint.github.application.GitHubService;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class GitHubController {

  private final GitHubService github;

  /** 404 {@code github.not-linked} or {@code github.missing}; 503 when GitHub is down and nothing is cached. */
  @GetMapping("/api/v1/users/{userId}/github")
  GitHubOverview overview(@PathVariable UUID userId) {
    return github.overview(userId);
  }
}
