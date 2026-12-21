package com.wint.post.application;

import com.wint.post.PeopleMentioned;
import com.wint.post.domain.PostText;
import com.wint.user.UserDirectory;
import com.wint.user.UserSummary;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/** Turns the {@code @usernames} in a text into people, and tells them, through an event. */
@Component
@RequiredArgsConstructor
class Mentions {

  private final UserDirectory users;
  private final ApplicationEventPublisher events;

  /** Unknown usernames and the author's own are ignored; blocks are the notifier's to respect. */
  void announce(UUID postId, @Nullable UUID commentId, UUID authorId, String text) {
    var usernames = PostText.mentions(text);
    if (usernames.isEmpty()) {
      return;
    }
    List<UUID> mentioned = users.findByUsernames(usernames).stream()
      .map(UserSummary::id)
      .filter(id -> !id.equals(authorId))
      .toList();
    if (!mentioned.isEmpty()) {
      events.publishEvent(new PeopleMentioned(postId, commentId, authorId, mentioned, Excerpts.of(text)));
    }
  }
}
