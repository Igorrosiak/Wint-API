package com.wint.github.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

/** What GitHub said about a member's account, and when: the cache in front of the GitHub API. */
@Getter
@Entity
@Table(name = "github_profiles")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class CachedGitHubProfile {

  @Id
  @Column(name = "user_id")
  private UUID userId;

  @Column(nullable = false)
  private String login;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private GitHubProfileStatus status;

  private @Nullable String payload;

  @Column(name = "fetched_at", nullable = false)
  private Instant fetchedAt;

  public static CachedGitHubProfile found(UUID userId, String login, String payload, Instant now) {
    return of(userId, login, GitHubProfileStatus.FOUND, payload, now);
  }

  public static CachedGitHubProfile missing(UUID userId, String login, Instant now) {
    return of(userId, login, GitHubProfileStatus.MISSING, null, now);
  }

  private static CachedGitHubProfile of(UUID userId, String login, GitHubProfileStatus status,
    @Nullable String payload, Instant now) {
    CachedGitHubProfile cached = new CachedGitHubProfile();
    cached.userId = userId;
    cached.login = login;
    cached.status = status;
    cached.payload = payload;
    cached.fetchedAt = now;
    return cached;
  }

  /** Describes this GitHub account (logins are case-insensitive) and is younger than the time to live. */
  public boolean isFreshFor(String currentLogin, Instant now, Duration ttl) {
    return describes(currentLogin) && fetchedAt.plus(ttl).isAfter(now);
  }

  public boolean describes(String currentLogin) {
    return login.equalsIgnoreCase(currentLogin);
  }
}
