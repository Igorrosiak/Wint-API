package com.wint.user.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param passwordResetTtl how long a password reset link stays valid
 * @param emailVerificationTtl how long an email verification link stays valid
 * @param deletionGracePeriod how long an account can still be brought back after asking to delete it
 */
@ConfigurationProperties(prefix = "wint.account")
public record AccountProperties(
  Duration passwordResetTtl,
  Duration emailVerificationTtl,
  Duration deletionGracePeriod
) {
}
