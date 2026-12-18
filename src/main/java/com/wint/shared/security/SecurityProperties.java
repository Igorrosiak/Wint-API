package com.wint.shared.security;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Duration;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "wint.security")
public record SecurityProperties(
  @NotNull Jwt jwt,
  @NotNull RefreshToken refreshToken,
  @NotEmpty List<String> allowedOrigins
) {

  public record Jwt(
    @NotBlank @Size(min = 32, message = "must have at least 256 bits") String secret,
    @NotBlank String issuer,
    @NotNull Duration accessTokenTtl
  ) {
  }

  public record RefreshToken(
    @NotNull Duration ttl,
    @NotBlank String cookieName,
    boolean cookieSecure
  ) {
  }
}
