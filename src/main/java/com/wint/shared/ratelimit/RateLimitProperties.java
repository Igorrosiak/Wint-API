package com.wint.shared.ratelimit;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import java.util.List;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Token-bucket limits per endpoint. Each rule allows {@code capacity} requests per {@code period}
 * for one client: the caller's IP address, or the signed-in user for {@code key: user}.
 */
@Validated
@ConfigurationProperties(prefix = "wint.rate-limit")
public record RateLimitProperties(boolean enabled, @Valid List<Rule> rules) {

  public RateLimitProperties {
    rules = rules == null ? List.of() : List.copyOf(rules);
  }

  public enum Key { IP, USER }

  public record Rule(
    @NotBlank String name,
    @Nullable String method,
    @NotBlank String path,
    @Positive long capacity,
    @NotNull Duration period,
    @Nullable Key key
  ) {

    public Key keyOrDefault() {
      return key == null ? Key.IP : key;
    }
  }
}
