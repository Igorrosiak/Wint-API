package com.wint.github.application;

import java.time.Duration;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param apiUrl  the GitHub REST API; tests point it at a local fake
 * @param token   optional token: raises GitHub's limit from 60 to 5,000 requests an hour
 * @param ttl     how long a member's data is served from the cache before GitHub is asked again
 * @param timeout connect and read timeout for each call to GitHub
 */
@ConfigurationProperties(prefix = "wint.github")
public record GitHubProperties(
  @DefaultValue("https://api.github.com") String apiUrl,
  @Nullable String token,
  @DefaultValue("6h") Duration ttl,
  @DefaultValue("5s") Duration timeout,
  @DefaultValue("1m") Duration pause
) {
}
