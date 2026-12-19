package com.wint.moderation.web;

import com.wint.moderation.ReportRequest;
import com.wint.moderation.application.ReportDecision;
import com.wint.moderation.application.ReportService;
import com.wint.moderation.application.ReportView;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import com.wint.shared.security.CurrentUserId;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Reporting profiles, and the moderators' queue (paths under /admin require the ADMIN role). */
@RestController
@RequiredArgsConstructor
class ReportController {

  private final ReportService reports;

  @PostMapping("/api/v1/users/{userId}/report")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void reportUser(@PathVariable UUID userId, @CurrentUserId UUID reporterId,
    @RequestBody @Valid ReportRequest request) {
    reports.reportUser(reporterId, userId, request);
  }

  @GetMapping("/api/v1/admin/reports")
  CursorPage<ReportView> queue(@RequestParam(required = false) @Nullable String cursor,
    @RequestParam(required = false) @Nullable Integer limit) {
    return reports.openReports(CursorRequest.of(cursor, limit));
  }

  @PutMapping("/api/v1/admin/reports/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void decide(@PathVariable UUID id, @CurrentUserId UUID moderatorId, @RequestBody @Valid ReportDecision decision) {
    reports.decide(id, moderatorId, decision);
  }
}
