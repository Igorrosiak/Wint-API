package com.wint.moderation;

import java.util.UUID;

/** Published when a user blocks another, so the follow graph drops the pair in both directions. */
public record UserBlocked(UUID blockerId, UUID blockedId) {
}
