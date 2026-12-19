package com.wint.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;

/** One S3-compatible store (S3Mock) for the whole test run, like PostgreSQL. */
@TestConfiguration(proxyBeanMethods = false)
public class S3MockContainerConfig {

  static final String BUCKET = "wint-media";
  private static final int PORT = 9090;

  @SuppressWarnings("resource")
  private static final GenericContainer<?> S3MOCK = new GenericContainer<>("adobe/s3mock:5.2.3")
    .withEnv("COM_ADOBE_TESTING_S3MOCK_STORE_INITIAL_BUCKETS", BUCKET)
    .withExposedPorts(PORT);

  @Bean
  DynamicPropertyRegistrar s3MockProperties() {
    if (!S3MOCK.isRunning()) {
      S3MOCK.start();
    }
    return registry -> {
      registry.add("wint.storage.endpoint", () -> "http://" + S3MOCK.getHost() + ":" + S3MOCK.getMappedPort(PORT));
      registry.add("wint.storage.bucket", () -> BUCKET);
      registry.add("wint.storage.access-key", () -> "test");
      registry.add("wint.storage.secret-key", () -> "test");
      registry.add("wint.storage.path-style-access", () -> "true");
    };
  }
}
