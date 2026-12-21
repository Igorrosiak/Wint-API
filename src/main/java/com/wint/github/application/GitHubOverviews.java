package com.wint.github.application;

import com.wint.github.application.GitHubOverview.LanguageShare;
import com.wint.github.application.GitHubOverview.Repository;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Turns what GitHub returned into what the profile shows. Pure, so the ranking is easy to test. */
final class GitHubOverviews {

  static final int TOP_REPOSITORIES = 6;
  static final int TOP_LANGUAGES = 5;

  private static final Comparator<GitHubApi.Repo> MOST_RELEVANT = Comparator
    .comparingInt(GitHubApi.Repo::stars).reversed()
    .thenComparing(GitHubApi.Repo::pushedAt, Comparator.nullsLast(Comparator.reverseOrder()));

  private GitHubOverviews() {
  }

  static GitHubOverview of(GitHubApi.Account account, Instant fetchedAt) {
    List<GitHubApi.Repo> own = account.repos().stream().filter(repo -> !repo.fork() && !repo.archived()).toList();
    List<Repository> top = own.stream().sorted(MOST_RELEVANT).limit(TOP_REPOSITORIES)
      .map(repo -> new Repository(repo.name(), repo.description(), repo.htmlUrl(), repo.language(), repo.stars(),
        repo.forks(), repo.pushedAt()))
      .toList();
    return new GitHubOverview(account.login(), account.name(), account.htmlUrl(), account.publicRepos(),
      account.followers(), languages(own), top, fetchedAt);
  }

  private static List<LanguageShare> languages(List<GitHubApi.Repo> repos) {
    Map<String, Long> counts = repos.stream().map(GitHubApi.Repo::language).filter(Objects::nonNull)
      .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
    return counts.entrySet().stream()
      .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
      .limit(TOP_LANGUAGES)
      .map(entry -> new LanguageShare(entry.getKey(), entry.getValue().intValue()))
      .toList();
  }
}
