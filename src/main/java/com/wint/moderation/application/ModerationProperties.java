package com.wint.moderation.application;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Moderation settings.
 *
 * @param autoHideAfter open reports, by different verified members, that hide a post or comment
 */
@Validated
@ConfigurationProperties(prefix = "wint.moderation")
public record ModerationProperties(@Min(1) int autoHideAfter) {
}
