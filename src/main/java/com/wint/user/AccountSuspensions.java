package com.wint.user;

import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import java.time.Duration;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Public API for moderators to suspend accounts. */
public interface AccountSuspensions {

  /**
   * Hides the account and ends its sessions. Replaces a suspension already in force.
   *
   * @param length how long it lasts; null until {@link #reinstate}
   */
  void suspend(UUID userId, @Nullable Duration length);

  /** Idempotent. */
  void reinstate(UUID userId);

  CursorPage<SuspendedAccount> suspended(CursorRequest page);
}
