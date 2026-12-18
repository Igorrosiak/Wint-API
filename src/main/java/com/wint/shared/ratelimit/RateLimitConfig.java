package com.wint.shared.ratelimit;

import com.wint.shared.error.ProblemResponseWriter;
import io.github.bucket4j.distributed.ExpirationAfterWriteStrategy;
import io.github.bucket4j.distributed.jdbc.PrimaryKeyMapper;
import io.github.bucket4j.distributed.proxy.ExpiredEntriesCleaner;
import io.github.bucket4j.postgresql.Bucket4jPostgreSQL;
import io.github.bucket4j.postgresql.PostgreSQLSelectForUpdateBasedProxyManager;
import java.time.Duration;
import javax.sql.DataSource;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.Scheduled;

@Configuration
@EnableConfigurationProperties(RateLimitProperties.class)
@ConditionalOnBooleanProperty(name = "wint.rate-limit.enabled", matchIfMissing = true)
class RateLimitConfig {

  @Bean
  PostgreSQLSelectForUpdateBasedProxyManager<String> rateLimitBuckets(DataSource dataSource) {
    return Bucket4jPostgreSQL.selectForUpdateBasedBuilder(dataSource)
      .primaryKeyMapper(PrimaryKeyMapper.STRING)
      .table("rate_limit_buckets")
      .idColumn("id")
      .stateColumn("state")
      .expiresAtColumn("expires_at")
      // A full bucket carries no information: its row can be deleted.
      .expirationAfterWrite(ExpirationAfterWriteStrategy.basedOnTimeForRefillingBucketUpToMax(Duration.ZERO))
      .build();
  }

  @Bean
  RateLimitFilter rateLimitFilter(RateLimitProperties properties,
    PostgreSQLSelectForUpdateBasedProxyManager<String> buckets, ProblemResponseWriter problems) {
    return new RateLimitFilter(properties, buckets, problems);
  }

  /** The filter runs inside the security chain (after authentication), not as a servlet filter. */
  @Bean
  FilterRegistrationBean<RateLimitFilter> rateLimitFilterServletRegistration(RateLimitFilter filter) {
    FilterRegistrationBean<RateLimitFilter> registration = new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }

  @Bean
  ExpiredBucketsCleanup expiredBucketsCleanup(PostgreSQLSelectForUpdateBasedProxyManager<String> buckets) {
    return new ExpiredBucketsCleanup(buckets);
  }

  record ExpiredBucketsCleanup(ExpiredEntriesCleaner cleaner) {

    private static final int BATCH_SIZE = 1_000;

    @Scheduled(fixedDelayString = "${wint.rate-limit.cleanup-interval:10m}")
    void removeExpired() {
      int removed;
      do {
        removed = cleaner.removeExpired(BATCH_SIZE);
      } while (removed == BATCH_SIZE);
    }
  }
}
