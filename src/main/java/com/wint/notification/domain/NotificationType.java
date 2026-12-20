package com.wint.notification.domain;

public enum NotificationType {
  POST_LIKED,
  POST_COMMENTED,
  USER_FOLLOWED,
  /** In a post, or in a comment on it when the notification has a comment id. */
  MENTIONED
}
