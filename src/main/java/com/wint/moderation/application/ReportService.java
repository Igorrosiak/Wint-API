package com.wint.moderation.application;

import com.wint.moderation.ContentRemoved;
import com.wint.moderation.ContentReports;
import com.wint.moderation.ReportRequest;
import com.wint.moderation.ReportTarget;
import com.wint.moderation.ReportedContent;
import com.wint.moderation.domain.Report;
import com.wint.moderation.domain.ReportRepository;
import com.wint.moderation.domain.ReportStatus;
import com.wint.shared.error.BusinessRuleException;
import com.wint.shared.error.NotFoundException;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import com.wint.shared.persistence.UuidV7;
import com.wint.user.UserDirectory;
import com.wint.user.UserSummary;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reports filed by users and the moderators' queue. */
@Service
@Transactional
public class ReportService implements ContentReports {

  private final ReportRepository reports;
  private final UserDirectory users;
  private final ApplicationEventPublisher events;
  private final Clock clock;
  private final MeterRegistry meters;

  public ReportService(ReportRepository reports, UserDirectory users, ApplicationEventPublisher events, Clock clock,
    MeterRegistry meters) {
    this.reports = reports;
    this.users = users;
    this.events = events;
    this.clock = clock;
    this.meters = meters;
  }

  @Override
  public void file(UUID reporterId, ReportedContent content, ReportRequest request) {
    if (content.ownerId().equals(reporterId)) {
      throw new BusinessRuleException("report.own-content", "You cannot report your own content");
    }
    var filing = new Report.Filing(reporterId, content.type(), content.id(), content.ownerId(),
      content.snapshot(), request.reason(), blankToNull(request.details()));
    if (reports.insertOnce(Report.open(UuidV7.next(clock), filing, clock.instant())) > 0) {
      meters.counter("wint.reports.filed", "target", content.type().name(), "reason", request.reason().name())
        .increment();
    }
  }

  /** A profile is reported as a whole; the snapshot keeps the name it had. */
  public void reportUser(UUID reporterId, UUID userId, ReportRequest request) {
    UserSummary user = users.findSummaries(List.of(userId)).get(userId);
    if (user == null) {
      throw NotFoundException.of("User", userId);
    }
    String snapshot = user.name() + " (@" + user.username() + ")";
    file(reporterId, new ReportedContent(ReportTarget.USER, userId, userId, snapshot), request);
  }

  @Transactional(readOnly = true)
  public CursorPage<ReportView> openReports(CursorRequest page) {
    var rows = reports.findByStatusAndIdLessThanOrderByIdDesc(ReportStatus.OPEN, page.before(), page.fetchSize());
    return CursorPage.of(rows, page, Report::getId, this::views);
  }

  /** Decides every open report about the same content at once. */
  public void decide(UUID reportId, UUID moderatorId, ReportDecision decision) {
    Report report = reports.findById(reportId).orElseThrow(() -> NotFoundException.of("Report", reportId));
    boolean remove = decision.verdict() == ReportDecision.Verdict.REMOVE;
    if (remove && report.getTargetType() == ReportTarget.USER) {
      throw new BusinessRuleException("report.cannot-remove-user", "Profiles cannot be removed from the queue");
    }
    ReportStatus status = remove ? ReportStatus.UPHELD : ReportStatus.DISMISSED;
    reports.resolveAll(report.getTargetType(), report.getTargetId(), status, clock.instant(), moderatorId);
    if (remove) {
      events.publishEvent(new ContentRemoved(report.getTargetType(), report.getTargetId()));
    }
  }

  private List<ReportView> views(List<Report> rows) {
    Set<UUID> people = new HashSet<>();
    rows.forEach(report -> {
      people.add(report.getReporterId());
      if (report.getTargetOwnerId() != null) {
        people.add(report.getTargetOwnerId());
      }
    });
    Map<UUID, UserSummary> summaries = users.findSummaries(people);
    Map<UUID, Long> counts = reports.countOpenByTarget(rows.stream().map(Report::getTargetId).toList()).stream()
      .collect(Collectors.toMap(ReportRepository.TargetCount::getTargetId, ReportRepository.TargetCount::getReports));
    return rows.stream().map(report -> new ReportView(
      report.getId(), report.getTargetType(), report.getTargetId(),
      report.getTargetOwnerId() == null ? null : summaries.get(report.getTargetOwnerId()),
      report.getSnapshot(), report.getReason(), report.getDetails(), summaries.get(report.getReporterId()),
      report.getCreatedAt(), counts.getOrDefault(report.getTargetId(), 1L)
    )).toList();
  }

  private static @Nullable String blankToNull(@Nullable String value) {
    return value == null || value.isBlank() ? null : value.strip();
  }
}
