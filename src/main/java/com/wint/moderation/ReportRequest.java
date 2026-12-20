package com.wint.moderation;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.jspecify.annotations.Nullable;

/** What a user says about the content they report. */
public record ReportRequest(@NotNull ReportReason reason, @Nullable @Size(max = 1000) String details) {
}
