package com.wint.messaging.application;

import com.wint.messaging.domain.Conversation;
import com.wint.messaging.domain.ConversationRepository;
import com.wint.messaging.domain.Message;
import com.wint.messaging.domain.MessageRepository;
import com.wint.moderation.BlockList;
import com.wint.shared.error.BusinessRuleException;
import com.wint.shared.error.ForbiddenException;
import com.wint.shared.error.NotFoundException;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import com.wint.shared.persistence.UuidV7;
import com.wint.user.UserDirectory;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writing and reading direct messages. Only verified members write; nobody writes to themselves,
 * nor across a block. A conversation is visible to its two members only: to anyone else it does
 * not exist (404, never 403).
 */
@Service
@Transactional
public class MessagingService {

  private final ConversationRepository conversations;
  private final MessageRepository messages;
  private final ConversationViews views;
  private final UserDirectory users;
  private final BlockList blocks;
  private final MessageRelay relay;
  private final Clock clock;
  private final Counter sent;

  public MessagingService(ConversationRepository conversations, MessageRepository messages, ConversationViews views,
    UserDirectory users, BlockList blocks, MessageRelay relay, Clock clock, MeterRegistry meters) {
    this.conversations = conversations;
    this.messages = messages;
    this.views = views;
    this.users = users;
    this.blocks = blocks;
    this.relay = relay;
    this.clock = clock;
    this.sent = meters.counter("wint.messages.sent");
  }

  /** The first message to someone, or the next one if they already talk. */
  public MessageView start(UUID senderId, StartConversationRequest request) {
    UUID recipientId = request.recipientId();
    if (senderId.equals(recipientId)) {
      throw new BusinessRuleException("message.self", "You cannot message yourself");
    }
    requireReachable(recipientId);
    UUID[] pair = Conversation.ordered(senderId, recipientId);
    conversations.insertIfAbsent(UuidV7.next(clock), pair[0], pair[1]);
    Conversation conversation = conversations.findByUserLowAndUserHigh(pair[0], pair[1]).orElseThrow();
    conversations.addMember(conversation.getId(), pair[0]);
    conversations.addMember(conversation.getId(), pair[1]);
    return write(conversation, senderId, request.body());
  }

  public MessageView reply(UUID senderId, UUID conversationId, SendMessageRequest request) {
    return write(load(conversationId, senderId), senderId, request.body());
  }

  @Transactional(readOnly = true)
  public CursorPage<ConversationView> inbox(UUID userId, CursorRequest page) {
    var rows = conversations.findInbox(userId, views.hiddenFrom(userId), page.before(), page.limit() + 1);
    return CursorPage.of(rows, page, Conversation::getLastMessageId, found -> views.of(found, userId));
  }

  @Transactional(readOnly = true)
  public ConversationView conversation(UUID userId, UUID conversationId) {
    return views.of(List.of(load(conversationId, userId)), userId).stream().findFirst()
      .orElseThrow(() -> NotFoundException.of("Conversation", conversationId));
  }

  /** The conversation with {@code otherId}, if they ever talked. */
  @Transactional(readOnly = true)
  public Optional<ConversationView> with(UUID userId, UUID otherId) {
    UUID[] pair = Conversation.ordered(userId, otherId);
    return conversations.findByUserLowAndUserHigh(pair[0], pair[1])
      .filter(found -> found.getLastMessageId() != null && !blocks.between(userId, otherId))
      .flatMap(found -> views.of(List.of(found), userId).stream().findFirst());
  }

  @Transactional(readOnly = true)
  public CursorPage<MessageView> history(UUID userId, UUID conversationId, CursorRequest page) {
    load(conversationId, userId);
    var rows = messages.findByConversationIdAndIdLessThanOrderByIdDesc(conversationId, page.before(), page.fetchSize());
    return CursorPage.of(rows, page, Message::getId, found -> found.stream().map(MessageView::of).toList());
  }

  /** Tells the other member ("seen") and the reader's other tabs (their badge clears). */
  public void markRead(UUID userId, UUID conversationId, ReadReceiptRequest request) {
    Conversation conversation = load(conversationId, userId);
    Message message = messages.findById(request.messageId())
      .filter(found -> found.getConversationId().equals(conversationId))
      .orElseThrow(() -> NotFoundException.of("Message", request.messageId()));
    if (conversations.markRead(conversationId, userId, message.getId()) > 0) {
      relay.frame(List.of(userId, conversation.otherThan(userId)),
        SocketFrames.Read.of(conversationId, userId, message.getId()));
    }
  }

  @Transactional(readOnly = true)
  public UnreadConversations unread(UUID userId) {
    // Through the directory, so a conversation the inbox leaves out (inactive account) is not counted.
    List<UUID> from = conversations.findUnreadFrom(userId, views.hiddenFrom(userId));
    return new UnreadConversations(users.findSummaries(from).size());
  }

  /** "Is typing…", sent to the other member only. Silently dropped across a block. */
  @Transactional(readOnly = true)
  public void typing(UUID userId, UUID conversationId) {
    conversations.findById(conversationId).filter(found -> found.includes(userId))
      .filter(found -> !blocks.between(userId, found.otherThan(userId)))
      .ifPresent(found ->
        relay.frame(List.of(found.otherThan(userId)), SocketFrames.Typing.of(conversationId, userId)));
  }

  private MessageView write(Conversation conversation, UUID senderId, String body) {
    if (!users.isEmailVerified(senderId)) {
      throw new ForbiddenException("message.unverified", "Confirm your email address to send messages");
    }
    UUID otherId = conversation.otherThan(senderId);
    requireReachable(otherId);
    if (blocks.between(senderId, otherId)) {
      throw new ForbiddenException("moderation.blocked", "You cannot interact with this user");
    }
    Message message = messages.saveAndFlush(Message.write(conversation.getId(), senderId, body.strip()));
    // An atomic update, not an entity change: two people writing at once must not conflict.
    conversations.advanceLastMessage(conversation.getId(), message.getId());
    // Your own message is read by you, so your inbox never shows it as unread.
    conversations.markRead(conversation.getId(), senderId, message.getId());
    sent.increment();
    relay.message(List.of(senderId, otherId), message.getId());
    return MessageView.of(message);
  }

  private void requireReachable(UUID userId) {
    if (!users.exists(userId)) {
      throw NotFoundException.of("User", userId);
    }
  }

  private Conversation load(UUID conversationId, UUID userId) {
    return conversations.findById(conversationId).filter(found -> found.includes(userId))
      .orElseThrow(() -> NotFoundException.of("Conversation", conversationId));
  }
}
