package com.wint.network;

import java.util.UUID;

/** Someone started following someone (following again is not an event). */
public record UserFollowed(UUID followerId, UUID followeeId) {
}
