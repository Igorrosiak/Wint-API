package com.wint.moderation.domain;

import com.wint.moderation.ReportTarget;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReportRepository extends JpaRepository<Report, UUID> {

  /** Idempotent: returns false when this reporter already reported the target. */
  @Modifying
  @Query(nativeQuery = true, value = """
    insert into reports (id, reporter_id, target_type, target_id, target_owner_id, snapshot, reason, details, status,
                         created_at)
    values (:#{#r.id}, :#{#r.reporterId}, :#{#r.targetType.name()}, :#{#r.targetId}, :#{#r.targetOwnerId},
            :#{#r.snapshot}, :#{#r.reason.name()}, :#{#r.details}, :#{#r.status.name()}, :#{#r.createdAt})
    on conflict on constraint uq_reports_once do nothing""")
  int insertOnce(@Param("r") Report report);

  List<Report> findByStatusAndIdLessThanOrderByIdDesc(ReportStatus status, UUID before, Limit limit);

  interface TargetCount {
    UUID getTargetId();

    long getReports();
  }

  @Query("""
    select r.targetId as targetId, count(r) as reports from Report r
    where r.status = com.wint.moderation.domain.ReportStatus.OPEN and r.targetId in :targetIds group by r.targetId""")
  List<TargetCount> countOpenByTarget(@Param("targetIds") Collection<UUID> targetIds);

  interface OpenReporter {
    UUID getTargetId();

    UUID getReporterId();
  }

  /** Who reported these posts and comments and still waits for a decision. */
  @Query("""
    select r.targetId as targetId, r.reporterId as reporterId from Report r
    where r.status = com.wint.moderation.domain.ReportStatus.OPEN and r.targetId in :targetIds
      and r.targetType <> com.wint.moderation.ReportTarget.USER""")
  List<OpenReporter> findOpenReporters(@Param("targetIds") Collection<UUID> targetIds);

  /** Held until the transaction ends, so two reports at once see each other when they are counted. */
  @Query(nativeQuery = true, value = "select 1 from pg_advisory_xact_lock(hashtextextended(:target, 0))")
  Integer lockTarget(@Param("target") String target);

  /** Resolves every open report about the same content at once: one decision per target. */
  @Modifying
  @Query("""
    update Report r set r.status = :status, r.resolvedAt = :now, r.resolvedBy = :moderatorId
    where r.targetType = :type and r.targetId = :targetId
      and r.status = com.wint.moderation.domain.ReportStatus.OPEN""")
  int resolveAll(@Param("type") ReportTarget type, @Param("targetId") UUID targetId,
    @Param("status") ReportStatus status, @Param("now") Instant now, @Param("moderatorId") UUID moderatorId);
}
