package com.wint.github.application;

import com.wint.github.domain.CachedGitHubProfile;
import com.wint.github.domain.CachedGitHubProfileRepository;
import com.wint.github.domain.GitHubProfileStatus;
import com.wint.shared.error.NotFoundException;
import com.wint.shared.error.UnavailableException;
import com.wint.user.UserDirectory;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

/**
 * A member's GitHub overview, served from the cache while it is fresh. When it is stale, GitHub is
 * asked again; if GitHub cannot answer, the stale copy is served rather than an error. Not
 * transactional on purpose: no database transaction stays open during the call to GitHub.
 */
@Service
public class GitHubService {

  private static final Logger LOG = LoggerFactory.getLogger(GitHubService.class);

  private final UserDirectory users;
  private final CachedGitHubProfileRepository cache;
  private final GitHubApi github;
  private final GitHubProperties properties;
  private final JsonMapper json;
  private final Clock clock;
  private final MeterRegistry meters;

  /** Insisting while GitHub is down or limiting us only delays pages and prolongs the limit. */
  private volatile Instant pausedUntil = Instant.EPOCH;

  public GitHubService(UserDirectory users, CachedGitHubProfileRepository cache, GitHubApi github,
    GitHubProperties properties, JsonMapper json, Clock clock, MeterRegistry meters) {
    this.users = users;
    this.cache = cache;
    this.github = github;
    this.properties = properties;
    this.json = json;
    this.clock = clock;
    this.meters = meters;
  }

  public GitHubOverview overview(UUID userId) {
    String login = loginOf(userId);
    Instant now = clock.instant();
    Optional<CachedGitHubProfile> cached = cache.findById(userId);
    if (cached.isPresent() && cached.get().isFreshFor(login, now, properties.ttl())) {
      count("hit");
      return read(cached.get());
    }
    if (now.isBefore(pausedUntil)) {
      return staleOrUnavailable(cached, login);
    }
    try {
      count("miss");
      return store(userId, login, github.fetch(login), now);
    } catch (GitHubUnavailableException ex) {
      LOG.warn("GitHub did not answer for {}: {}", login, ex.getMessage());
      pausedUntil = now.plus(properties.pause());
      return staleOrUnavailable(cached, login);
    }
  }

  private GitHubOverview staleOrUnavailable(Optional<CachedGitHubProfile> cached, String login) {
    return cached.filter(stale -> stale.describes(login)).map(stale -> {
      count("stale");
      return read(stale);
    }).orElseThrow(() -> new UnavailableException("github.unavailable", "GitHub is unavailable"));
  }

  private String loginOf(UUID userId) {
    String link = users.getAccount(userId).links().github();
    return Optional.ofNullable(link).flatMap(GitHubLogins::of)
      .orElseThrow(() -> new NotFoundException("github.not-linked", "The profile links no GitHub account"));
  }

  private GitHubOverview store(UUID userId, String login, Optional<GitHubApi.Account> account, Instant now) {
    if (account.isEmpty()) {
      cache.save(CachedGitHubProfile.missing(userId, login, now));
      throw missing();
    }
    GitHubOverview overview = GitHubOverviews.of(account.get(), now);
    cache.save(CachedGitHubProfile.found(userId, login, json.writeValueAsString(overview), now));
    return overview;
  }

  private GitHubOverview read(CachedGitHubProfile cached) {
    if (cached.getStatus() == GitHubProfileStatus.MISSING || cached.getPayload() == null) {
      throw missing();
    }
    return json.readValue(cached.getPayload(), GitHubOverview.class);
  }

  private static NotFoundException missing() {
    return new NotFoundException("github.missing", "GitHub has no account with the linked login");
  }

  private void count(String result) {
    meters.counter("wint.github.lookups", "result", result).increment();
  }
}
