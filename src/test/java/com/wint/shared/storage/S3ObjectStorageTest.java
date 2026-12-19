package com.wint.shared.storage;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.retry.RetryMode;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

class S3ObjectStorageTest {

  /** Nothing listens on port 1: every call fails the way an unreachable storage does. */
  private final S3Client unreachable = S3Client.builder()
    .endpointOverride(URI.create("http://localhost:1"))
    .region(Region.US_EAST_1)
    .credentialsProvider(StaticCredentialsProvider.create(AwsBasicCredentials.create("key", "secret")))
    .forcePathStyle(true)
    .overrideConfiguration(config -> config.retryStrategy(RetryMode.STANDARD).retryStrategy(b -> b.maxAttempts(1)))
    .build();

  private final ObjectStorage storage = new S3ObjectStorage(unreachable, "bucket");

  @AfterEach
  void close() {
    unreachable.close();
  }

  @Test
  void storageFailuresSurfaceAsStorageUnavailable() {
    assertThatThrownBy(() -> storage.put("avatars/a.png", new byte[] {1}, "image/png"))
      .isInstanceOf(StorageUnavailableException.class)
      .hasMessageContaining("store object avatars/a.png");
    assertThatThrownBy(() -> storage.get("avatars/a.png")).isInstanceOf(StorageUnavailableException.class);
    assertThatThrownBy(() -> storage.delete("avatars/a.png")).isInstanceOf(StorageUnavailableException.class);
    assertThatThrownBy(() -> storage.forEach("avatars/", object -> { }))
      .isInstanceOf(StorageUnavailableException.class);
  }
}
