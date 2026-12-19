package com.wint.notification.domain;

public interface NotificationWriter {

  /**
   * Stores the notification unless an identical one exists (liking, unliking and liking again
   * notifies once) or its post or comment is already gone (the listener runs after the fact).
   *
   * @return whether a row was written
   */
  boolean insertOnce(NewNotification notification);
}
