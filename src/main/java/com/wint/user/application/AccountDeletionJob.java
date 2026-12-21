package com.wint.user.application;

import com.wint.user.domain.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.Limit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Deletes for good the accounts whose grace period is over (ADR-0016). Each account has its own
 * transaction, so one failure neither stops nor undoes the others: it is tried again next time.
 * The job is idempotent: if several instances run it, each account is still deleted once.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AccountDeletionJob {

  private static final Limit BATCH = Limit.of(500);

  private final UserRepository users;
  private final AccountStatusService accounts;
  private final Clock clock;

  @Scheduled(cron = "${wint.account.deletion-cron:0 45 * * * *}")
  public void deleteDue() {
    Instant now = clock.instant();
    for (UUID userId : users.findDueForDeletion(now, BATCH)) {
      try {
        accounts.deleteIfDue(userId);
      } catch (DataAccessException ex) {
        // Its owner signed in, or another instance deleted it, at this very moment; or a real failure.
        log.warn("Account {} was not deleted now; it is checked again on the next run", userId, ex);
      }
    }
  }
}
