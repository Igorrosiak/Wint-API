package com.wint.moderation.application;

import com.wint.moderation.ContentHidden;
import com.wint.moderation.ReportTarget;
import com.wint.moderation.domain.ReportRepository;
import com.wint.user.UserDirectory;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * Hides a post or comment once enough people reported it, until a moderator decides. Only active
 * accounts with a confirmed email count, so a handful of throwaway sign-ups cannot silence anyone.
 * Profiles are never hidden this way: suspending someone is always a person's decision.
 */
@Component
@RequiredArgsConstructor
class AutoHide {

  private final ReportRepository reports;
  private final UserDirectory users;
  private final ModerationProperties properties;
  private final ApplicationEventPublisher events;
  private final MeterRegistry meters;

  /** After a new report. Reports of the same content are counted one at a time, so none is missed. */
  void onReport(ReportTarget type, UUID targetId) {
    if (type == ReportTarget.USER) {
      return;
    }
    reports.lockTarget(targetId.toString());
    if (hiddenAmong(Set.of(targetId)).contains(targetId)) {
      events.publishEvent(new ContentHidden(type, targetId, true));
      meters.counter("wint.reports.hidden", "target", type.name()).increment();
    }
  }

  /** Those of {@code contentIds} with enough open reports to be out of sight. */
  Set<UUID> hiddenAmong(Collection<UUID> contentIds) {
    Map<UUID, Set<UUID>> reporters = new HashMap<>();
    Set<UUID> everyone = new HashSet<>();
    reports.findOpenReporters(contentIds).forEach(row -> {
      reporters.computeIfAbsent(row.getTargetId(), id -> new HashSet<>()).add(row.getReporterId());
      everyone.add(row.getReporterId());
    });
    Set<UUID> verified = users.findVerifiedAmong(everyone);
    return reporters.entrySet().stream()
      .filter(entry -> entry.getValue().stream().filter(verified::contains).count() >= properties.autoHideAfter())
      .map(Map.Entry::getKey)
      .collect(Collectors.toSet());
  }
}
