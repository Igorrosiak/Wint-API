package com.wint.user.application;

import java.time.Instant;

/** When the account will be deleted for good, unless its owner signs in before. */
public record ScheduledDeletion(Instant dueAt) {
}
