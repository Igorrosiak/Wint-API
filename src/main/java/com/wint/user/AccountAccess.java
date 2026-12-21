package com.wint.user;

import java.util.UUID;

/** Public API for whoever signs users in: which accounts may, and what signing in does to them. */
public interface AccountAccess {

  /**
   * Lets a user in after their password was checked. A deactivated account becomes active again;
   * a suspended one is refused.
   */
  void enter(UUID userId);

  /** Refuses an account that is suspended, deactivated or gone. */
  void requireActive(UUID userId);
}
