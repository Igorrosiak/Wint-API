package com.wint.network.application;

/** Follower counts for a profile, and whether the signed-in user follows it. */
public record FollowStats(long followers, long following, boolean followedByMe) {
}
