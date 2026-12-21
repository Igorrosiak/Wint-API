package com.wint.notification.application;

import com.wint.network.UserFollowed;
import com.wint.notification.domain.NotificationType;
import com.wint.post.PeopleMentioned;
import com.wint.post.PostCommented;
import com.wint.post.PostLiked;
import com.wint.post.PostPublished;
import lombok.RequiredArgsConstructor;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Reacts to other modules' events after their transaction commits, in a transaction of its own.
 * The events are kept in the event publication table until a listener completes (transactional
 * outbox): a crash between the like and its notification delays the notification, it does not lose it.
 */
@Component
@RequiredArgsConstructor
class NotificationListeners {

  private final NotificationService notifications;
  private final LiveEvents live;

  @ApplicationModuleListener
  void on(PostLiked event) {
    notifications.notify(event.postAuthorId(), event.likerId(), NotificationType.POST_LIKED, event.postId(), null,
      event.postExcerpt());
  }

  @ApplicationModuleListener
  void on(PostCommented event) {
    notifications.notify(event.postAuthorId(), event.commenterId(), NotificationType.POST_COMMENTED, event.postId(),
      event.commentId(), event.commentExcerpt());
  }

  @ApplicationModuleListener
  void on(UserFollowed event) {
    notifications.notify(event.followeeId(), event.followerId(), NotificationType.USER_FOLLOWED, null, null, null);
  }

  /** One notification per person, post and comment: an edit that keeps the mention does not repeat it. */
  @ApplicationModuleListener
  void on(PeopleMentioned event) {
    for (var mentionedId : event.mentionedIds()) {
      notifications.notify(mentionedId, event.authorId(), NotificationType.MENTIONED, event.postId(),
        event.commentId(), event.excerpt());
    }
  }

  /** New posts are not stored as notifications: connected followers get a live "post" event. */
  @ApplicationModuleListener
  void on(PostPublished event) {
    live.toFollowersOf(event.authorId(), LiveEvents.POST, new LivePost(event.postId(), event.authorId()));
  }
}
