package com.wint.messaging.application;

import com.wint.user.UserSummary;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * A conversation as one of its members sees it. {@code unread}: the latest message is newer than
 * what they read. {@code otherLastReadMessageId}: how far the other member read, for "seen" marks.
 */
public record ConversationView(
  UUID id, UserSummary other, @Nullable MessageView lastMessage, boolean unread,
  @Nullable UUID otherLastReadMessageId
) {
}
