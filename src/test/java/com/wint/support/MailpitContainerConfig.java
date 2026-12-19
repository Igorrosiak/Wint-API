package com.wint.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.containers.GenericContainer;

/** One SMTP server (Mailpit) for the whole test run; {@link Mailbox} reads what it caught. */
@TestConfiguration(proxyBeanMethods = false)
public class MailpitContainerConfig {

  private static final int SMTP_PORT = 1025;
  private static final int API_PORT = 8025;

  @SuppressWarnings("resource")
  static final GenericContainer<?> MAILPIT = new GenericContainer<>("axllent/mailpit:v1.29")
    .withExposedPorts(SMTP_PORT, API_PORT);

  @Bean
  DynamicPropertyRegistrar mailpitProperties() {
    if (!MAILPIT.isRunning()) {
      MAILPIT.start();
    }
    return registry -> {
      registry.add("spring.mail.host", MAILPIT::getHost);
      registry.add("spring.mail.port", () -> MAILPIT.getMappedPort(SMTP_PORT));
    };
  }

  @Bean
  Mailbox mailbox() {
    return new Mailbox("http://" + MAILPIT.getHost() + ":" + MAILPIT.getMappedPort(API_PORT));
  }
}
