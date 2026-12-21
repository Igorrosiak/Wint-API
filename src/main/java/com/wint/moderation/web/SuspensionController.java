package com.wint.moderation.web;

import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import com.wint.user.AccountSuspensions;
import com.wint.user.SuspendedAccount;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Accounts under suspension, for moderators. Suspending happens when a report is decided. */
@RestController
@RequestMapping("/api/v1/admin/suspensions")
@RequiredArgsConstructor
class SuspensionController {

  private final AccountSuspensions suspensions;

  @GetMapping
  CursorPage<SuspendedAccount> suspended(@RequestParam(required = false) @Nullable String cursor,
    @RequestParam(required = false) @Nullable Integer limit) {
    return suspensions.suspended(CursorRequest.of(cursor, limit));
  }

  /** Ends the suspension early. Idempotent. */
  @DeleteMapping("/{userId}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void reinstate(@PathVariable UUID userId) {
    suspensions.reinstate(userId);
  }
}
