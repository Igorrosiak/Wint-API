package com.wint.user.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/** How long the links sent by email stay valid. */
@ConfigurationProperties(prefix = "wint.account")
public record AccountProperties(Duration passwordResetTtl, Duration emailVerificationTtl) {
}
