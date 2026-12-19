package com.wint.notification.application;

/** Live event "notification": a new notification and the recipient's unread count after it. */
public record LiveNotification(NotificationView notification, long unreadCount) {
}
