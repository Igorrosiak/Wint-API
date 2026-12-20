package com.wint.github.application;

import java.time.Instant;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * A member's public GitHub activity, as of {@code fetchedAt}: their most starred repositories
 * (forks and archived ones left out) and the languages they use most, by number of repositories.
 */
public record GitHubOverview(
  String login,
  @Nullable String name,
  String profileUrl,
  int publicRepos,
  int followers,
  List<LanguageShare> languages,
  List<Repository> repositories,
  Instant fetchedAt
) {

  public record LanguageShare(String name, int repositories) {
  }

  public record Repository(
    String name, @Nullable String description, String url, @Nullable String language, int stars, int forks,
    @Nullable Instant pushedAt
  ) {
  }
}
