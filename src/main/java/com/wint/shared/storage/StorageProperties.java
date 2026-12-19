package com.wint.shared.storage;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.net.URI;
import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Any S3-compatible store: AWS S3 in production (endpoint left empty, credentials from the
 * default provider chain), S3Mock locally and in tests.
 */
@Validated
@ConfigurationProperties(prefix = "wint.storage")
public record StorageProperties(
  @NotBlank String bucket,
  @NotBlank String region,
  @Nullable URI endpoint,
  @Nullable String accessKey,
  @Nullable String secretKey,
  @NotNull Boolean pathStyleAccess
) {
}
