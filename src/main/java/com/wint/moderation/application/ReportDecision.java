package com.wint.moderation.application;

import jakarta.validation.constraints.NotNull;

/** A moderator's verdict. REMOVE deletes the reported post or comment. */
public record ReportDecision(@NotNull Verdict verdict) {

  public enum Verdict {
    DISMISS,
    REMOVE
  }
}
