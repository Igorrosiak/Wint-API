package com.wint.moderation.domain;

import com.wint.moderation.ReportReason;
import com.wint.moderation.ReportTarget;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

@Getter
@Entity
@Table(name = "reports")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Report {

  @Id
  private UUID id;

  @Column(name = "reporter_id", nullable = false)
  private UUID reporterId;

  @Enumerated(EnumType.STRING)
  @Column(name = "target_type", nullable = false, length = 20)
  private ReportTarget targetType;

  @Column(name = "target_id", nullable = false)
  private UUID targetId;

  @Column(name = "target_owner_id")
  private @Nullable UUID targetOwnerId;

  @Column(nullable = false, length = 3000)
  private String snapshot;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private ReportReason reason;

  @Column(length = 1000)
  private @Nullable String details;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 20)
  private ReportStatus status;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "resolved_at")
  private @Nullable Instant resolvedAt;

  @Column(name = "resolved_by")
  private @Nullable UUID resolvedBy;

  public record Filing(UUID reporterId, ReportTarget targetType, UUID targetId, UUID targetOwnerId, String snapshot,
    ReportReason reason, @Nullable String details) {
  }

  public static Report open(UUID id, Filing filing, Instant now) {
    Report report = new Report();
    report.id = id;
    report.reporterId = filing.reporterId();
    report.targetType = filing.targetType();
    report.targetId = filing.targetId();
    report.targetOwnerId = filing.targetOwnerId();
    report.snapshot = filing.snapshot();
    report.reason = filing.reason();
    report.details = filing.details();
    report.status = ReportStatus.OPEN;
    report.createdAt = now;
    return report;
  }
}
