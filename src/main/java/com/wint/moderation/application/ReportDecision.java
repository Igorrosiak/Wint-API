package com.wint.moderation.application;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.jspecify.annotations.Nullable;

/**
 * A moderator's verdict. REMOVE deletes the reported post or comment; SUSPEND does too, and
 * suspends the account behind it.
 *
 * @param suspensionDays for SUSPEND: how long; null until a moderator lifts it
 */
public record ReportDecision(@NotNull Verdict verdict, @Nullable @Min(1) @Max(365) Integer suspensionDays) {

  public enum Verdict {
    DISMISS,
    REMOVE,
    SUSPEND
  }
}
