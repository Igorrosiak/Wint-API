package com.wint.github.application;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.wint.github.domain.CachedGitHubProfileRepository;
import com.wint.shared.error.UnavailableException;
import com.wint.user.UserDirectory;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class GitHubServiceTest {

  private static final Instant NOON = Instant.parse("2026-12-21T12:00:00Z");

  private final UserDirectory users = mock(UserDirectory.class, RETURNS_DEEP_STUBS);
  private final GitHubApi github = mock(GitHubApi.class);
  private final Clock clock = mock(Clock.class);
  private final GitHubService service = new GitHubService(users, mock(CachedGitHubProfileRepository.class), github,
    new GitHubProperties("http://github.test", null, Duration.ofHours(6), Duration.ofSeconds(5), Duration.ofMinutes(1)),
    JsonMapper.shared(), clock, new SimpleMeterRegistry());

  @Test
  void leavesGitHubAloneForAWhileAfterAFailure() {
    when(users.getAccount(any()).links().github()).thenReturn("https://github.com/ada");
    when(github.fetch("ada")).thenThrow(new GitHubUnavailableException("GitHub answered 403", null));

    lookUpAt(NOON);
    lookUpAt(NOON.plusSeconds(30));
    verify(github, times(1)).fetch("ada");

    lookUpAt(NOON.plusSeconds(61));
    verify(github, times(2)).fetch("ada");
  }

  private void lookUpAt(Instant moment) {
    when(clock.instant()).thenReturn(moment);
    assertThatThrownBy(() -> service.overview(UUID.randomUUID())).isInstanceOf(UnavailableException.class);
  }
}
