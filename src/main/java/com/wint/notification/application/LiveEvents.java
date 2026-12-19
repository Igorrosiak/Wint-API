package com.wint.notification.application;

import java.util.UUID;

/**
 * Sends live events to users, wherever they are connected: every API instance receives them and
 * delivers to its own connections (see {@link LiveRelay}).
 */
public interface LiveEvents {

  String NOTIFICATION = "notification";
  String POST = "post";
  String READ = "read";

  void toUser(UUID userId, String event, Object payload);

  /** To the followers of {@code authorId} who are connected anywhere. */
  void toFollowersOf(UUID authorId, String event, Object payload);
}
