package com.wint.messaging.application;

import com.wint.messaging.domain.Conversation;
import com.wint.messaging.domain.ConversationRepository;
import com.wint.messaging.domain.ConversationRepository.ReadMarker;
import com.wint.messaging.domain.MessageRepository;
import com.wint.moderation.BlockList;
import com.wint.user.UserDirectory;
import com.wint.user.UserSummary;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/** Turns a page of conversations into views with three batched lookups, never one per row. */
@Component
@RequiredArgsConstructor
class ConversationViews {

  /** Stands in for "nobody" in {@code not in (...)}, which SQL cannot write with an empty list. */
  private static final UUID NOBODY = new UUID(0, 0);

  private final ConversationRepository conversations;
  private final MessageRepository messages;
  private final UserDirectory users;
  private final BlockList blocks;

  Set<UUID> hiddenFrom(UUID userId) {
    Set<UUID> hidden = new HashSet<>(blocks.hiddenFrom(userId));
    hidden.add(NOBODY);
    return hidden;
  }

  List<ConversationView> of(List<Conversation> page, UUID viewerId) {
    if (page.isEmpty()) {
      return List.of();
    }
    Map<UUID, UserSummary> others = users.findSummaries(page.stream().map(found -> found.otherThan(viewerId)).toList());
    Map<UUID, MessageView> last = messages.findAllById(page.stream().map(Conversation::getLastMessageId)
      .filter(Objects::nonNull).toList()).stream().map(MessageView::of)
      .collect(Collectors.toMap(MessageView::conversationId, view -> view));
    Map<String, UUID> read = conversations.findReadMarkers(page.stream().map(Conversation::getId).toList()).stream()
      .filter(marker -> marker.getLastReadMessageId() != null)
      .collect(Collectors.toMap(marker -> key(marker.getConversationId(), marker.getUserId()),
        ReadMarker::getLastReadMessageId));
    return page.stream().filter(found -> others.containsKey(found.otherThan(viewerId)))
      .map(found -> view(found, viewerId, others, last, read)).toList();
  }

  private static ConversationView view(Conversation conversation, UUID viewerId, Map<UUID, UserSummary> others,
    Map<UUID, MessageView> last, Map<String, UUID> read) {
    UUID otherId = conversation.otherThan(viewerId);
    @Nullable MessageView lastMessage = last.get(conversation.getId());
    @Nullable UUID mine = read.get(key(conversation.getId(), viewerId));
    boolean unread = lastMessage != null && (mine == null || after(lastMessage.id(), mine));
    return new ConversationView(conversation.getId(), others.get(otherId), lastMessage, unread,
      read.get(key(conversation.getId(), otherId)));
  }

  /** Unsigned, like PostgreSQL's uuid order (and UUIDv7's time order). */
  private static boolean after(UUID one, UUID other) {
    return Conversation.ordered(one, other)[1].equals(one) && !one.equals(other);
  }

  private static String key(UUID conversationId, UUID userId) {
    return conversationId + ":" + userId;
  }
}
