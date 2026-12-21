package com.wint.user.application;

import com.wint.shared.error.BusinessRuleException;
import com.wint.shared.error.ForbiddenException;
import com.wint.shared.error.UnauthorizedException;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import com.wint.user.AccountAccess;
import com.wint.user.AccountClosed;
import com.wint.user.AccountSuspensions;
import com.wint.user.SuspendedAccount;
import com.wint.user.domain.Role;
import com.wint.user.domain.User;
import com.wint.user.domain.UserRepository;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Closing accounts, for a while or for good (ADR-0016). Whether an account is active is worked out
 * from its dates when it is read, so a suspension ends on time without a job to end it.
 */
@Service
@Transactional
public class AccountStatusService implements AccountAccess, AccountSuspensions {

  private final UserRepository users;
  private final UserService userService;
  private final AvatarCleanup avatarCleanup;
  private final ApplicationEventPublisher events;
  private final Clock clock;
  private final MeterRegistry meters;
  private final AccountProperties properties;

  public AccountStatusService(UserRepository users, UserService userService, AvatarCleanup avatarCleanup,
    ApplicationEventPublisher events, Clock clock, MeterRegistry meters,
    AccountProperties properties) {
    this.users = users;
    this.userService = userService;
    this.avatarCleanup = avatarCleanup;
    this.events = events;
    this.clock = clock;
    this.meters = meters;
    this.properties = properties;
  }

  /** Hides the account until its owner signs in again. Nothing is deleted. */
  public void deactivate(UUID userId, PasswordConfirmation confirmation) {
    User user = userService.load(userId);
    userService.requirePassword(user, confirmation.password());
    user.deactivate(clock.instant());
    close(userId, "deactivated");
  }

  /** Hides the account now and deletes it after the grace period, unless its owner signs in before. */
  public ScheduledDeletion scheduleDeletion(UUID userId, PasswordConfirmation confirmation) {
    User user = userService.load(userId);
    userService.requirePassword(user, confirmation.password());
    Instant now = clock.instant();
    Instant dueAt = now.plus(properties.deletionGracePeriod());
    user.scheduleDeletion(now, dueAt);
    close(userId, "deletion-scheduled");
    return new ScheduledDeletion(dueAt);
  }

  /**
   * Deletes the account and, by foreign key, everything it owns. Checks the date again: the owner
   * may have come back since the job listed the account. If they do so meanwhile, the version check
   * makes one of the two fail.
   */
  void deleteIfDue(UUID userId) {
    users.findById(userId).filter(user -> user.isDueForDeletion(clock.instant())).ifPresent(this::delete);
  }

  private void delete(User user) {
    users.delete(user);
    if (user.getAvatarKey() != null) {
      avatarCleanup.deleteAfterCommit(user.getAvatarKey());
    }
    count("deleted");
  }

  @Override
  public void enter(UUID userId) {
    User user = userService.load(userId);
    requireNotSuspended(user);
    user.reinstate();
    user.reactivate();
  }

  /**
   * Suspended is a 403 that says so. Deactivated or deleted is a 401: the access token outlived
   * its account, and the client should drop the session.
   */
  @Override
  @Transactional(readOnly = true)
  public void requireActive(UUID userId) {
    User user = users.findById(userId).orElseThrow(AccountStatusService::signedOut);
    requireNotSuspended(user);
    if (!user.isActive(clock.instant())) {
      throw signedOut();
    }
  }

  @Override
  public void suspend(UUID userId, @Nullable Duration length) {
    User user = userService.load(userId);
    if (user.getRole() == Role.ADMIN) {
      throw new BusinessRuleException("suspension.moderator", "Moderators cannot be suspended");
    }
    Instant now = clock.instant();
    user.suspend(now, length == null ? null : now.plus(length));
    close(userId, "suspended");
  }

  @Override
  public void reinstate(UUID userId) {
    userService.load(userId).reinstate();
  }

  @Override
  @Transactional(readOnly = true)
  public CursorPage<SuspendedAccount> suspended(CursorRequest page) {
    var rows = users.findSuspended(clock.instant(), page.before(), page.fetchSize());
    return CursorPage.of(rows, page, User::getId, found -> found.stream()
      .map(user -> new SuspendedAccount(UserViews.summary(user), user.getSuspendedAt(), user.getSuspendedUntil()))
      .toList());
  }

  private void requireNotSuspended(User user) {
    if (user.isSuspended(clock.instant())) {
      Instant until = user.getSuspendedUntil();
      throw new ForbiddenException("account.suspended", "This account is suspended",
        until == null ? Map.of() : Map.of("suspendedUntil", until));
    }
  }

  private void close(UUID userId, String how) {
    events.publishEvent(new AccountClosed(userId));
    count(how);
  }

  private void count(String how) {
    meters.counter("wint.accounts.closed", "how", how).increment();
  }

  private static UnauthorizedException signedOut() {
    return new UnauthorizedException("auth.required", "Authentication is required");
  }
}
