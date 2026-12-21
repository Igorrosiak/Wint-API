package com.wint.user;

import java.time.Instant;
import org.jspecify.annotations.Nullable;

/**
 * An account under suspension.
 *
 * @param until when it ends by itself; null when only a moderator can end it
 */
public record SuspendedAccount(UserSummary user, Instant since, @Nullable Instant until) {
}
