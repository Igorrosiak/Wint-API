package com.wint.moderation.application;

import com.wint.moderation.ReportReason;
import com.wint.moderation.ReportTarget;
import com.wint.user.UserSummary;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A report in the moderation queue.
 *
 * @param openReportsOnTarget how many people reported the same content and wait for a decision
 * @param hidden whether those reports hid the post or comment until the decision
 */
public record ReportView(
  UUID id,
  ReportTarget targetType,
  UUID targetId,
  @Nullable UserSummary targetOwner,
  String snapshot,
  ReportReason reason,
  @Nullable String details,
  @Nullable UserSummary reporter,
  Instant createdAt,
  long openReportsOnTarget,
  boolean hidden
) {
}
