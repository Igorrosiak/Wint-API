package com.wint.github.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.jspecify.annotations.Nullable;

/** The GitHub REST API, as far as Wint needs it. Implemented in infrastructure. */
public interface GitHubApi {

  /**
   * The account and its own public repositories; empty when GitHub has no such account.
   *
   * @throws GitHubUnavailableException when GitHub cannot answer now (down, slow, rate limited)
   */
  Optional<Account> fetch(String login);

  record Account(String login, @Nullable String name, String htmlUrl, int publicRepos, int followers,
    List<Repo> repos) {
  }

  record Repo(String name, @Nullable String description, String htmlUrl, @Nullable String language, int stars,
    int forks, boolean fork, boolean archived, @Nullable Instant pushedAt) {
  }
}
