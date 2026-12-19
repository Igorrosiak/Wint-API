package com.wint.support;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * One PostgreSQL container for the whole test run, shared by every Spring context. It is not a
 * bean on purpose: Spring stops container beans when their context closes, and a context closed
 * early (evicted from the cache, or failed to start) would take the database away from all the
 * tests after it.
 */
@TestConfiguration(proxyBeanMethods = false)
public class PostgresContainerConfig {

  private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:17-alpine");

  @Bean
  DynamicPropertyRegistrar postgresProperties() {
    if (!POSTGRES.isRunning()) {
      POSTGRES.start();
    }
    return registry -> {
      registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
      registry.add("spring.datasource.username", POSTGRES::getUsername);
      registry.add("spring.datasource.password", POSTGRES::getPassword);
    };
  }
}
