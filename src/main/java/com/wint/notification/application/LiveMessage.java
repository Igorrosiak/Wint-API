package com.wint.notification.application;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A live event on its way to the instances: for one user, or for the followers of an author.
 * {@code json} is the event's payload, already serialized.
 */
public record LiveMessage(@Nullable UUID userId, @Nullable UUID followersOf, String event, String json) {
}
