package com.wint.messaging.domain;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> {

  Optional<Conversation> findByUserLowAndUserHigh(UUID userLow, UUID userHigh);

  /** Creates the pair's conversation unless it exists; two first messages at once still make one. */
  @Modifying
  @Query(nativeQuery = true, value = """
    insert into conversations (id, user_low, user_high, created_at, updated_at)
    values (:id, :userLow, :userHigh, now(), now())
    on conflict on constraint uq_conversations_pair do nothing
    """)
  void insertIfAbsent(@Param("id") UUID id, @Param("userLow") UUID userLow, @Param("userHigh") UUID userHigh);

  /**
   * The member's conversations with at least one message, most recently active first, leaving out
   * the people in {@code hidden} (never empty: pass a placeholder id when nobody is hidden).
   */
  @Query(nativeQuery = true, value = """
    select c.* from conversation_members m join conversations c on c.id = m.conversation_id
    where m.user_id = :userId and c.last_message_id < :before
      and c.user_low not in (:hidden) and c.user_high not in (:hidden)
    order by c.last_message_id desc
    limit :limit
    """)
  List<Conversation> findInbox(@Param("userId") UUID userId, @Param("hidden") Collection<UUID> hidden,
    @Param("before") UUID before, @Param("limit") int limit);

  /** Moves forward only (UUIDv7 ids are time-ordered), whatever order concurrent sends commit in. */
  @Modifying
  @Query(nativeQuery = true, value = """
    update conversations
    set last_message_id = greatest(coalesce(last_message_id, :messageId), :messageId), updated_at = now()
    where id = :conversationId
    """)
  void advanceLastMessage(@Param("conversationId") UUID conversationId, @Param("messageId") UUID messageId);

  @Modifying
  @Query(nativeQuery = true, value = """
    insert into conversation_members (conversation_id, user_id) values (:conversationId, :userId)
    on conflict do nothing
    """)
  void addMember(@Param("conversationId") UUID conversationId, @Param("userId") UUID userId);

  /** Moves the read marker forward only: a late or repeated receipt never un-reads anything. */
  @Modifying
  @Query(nativeQuery = true, value = """
    update conversation_members
    set last_read_message_id = :messageId
    where conversation_id = :conversationId and user_id = :userId
      and (last_read_message_id is null or last_read_message_id < :messageId)
    """)
  int markRead(@Param("conversationId") UUID conversationId, @Param("userId") UUID userId,
    @Param("messageId") UUID messageId);

  @Query(nativeQuery = true, value = """
    select conversation_id as conversationId, user_id as userId, last_read_message_id as lastReadMessageId
    from conversation_members where conversation_id in (:conversationIds)
    """)
  List<ReadMarker> findReadMarkers(@Param("conversationIds") Collection<UUID> conversationIds);

  /** Whom the member has unread messages from, leaving out hidden people. */
  @Query(nativeQuery = true, value = """
    select case when c.user_low = :userId then c.user_high else c.user_low end
    from conversation_members m join conversations c on c.id = m.conversation_id
    where m.user_id = :userId and c.last_message_id is not null
      and (m.last_read_message_id is null or c.last_message_id > m.last_read_message_id)
      and c.user_low not in (:hidden) and c.user_high not in (:hidden)
    """)
  List<UUID> findUnreadFrom(@Param("userId") UUID userId, @Param("hidden") Collection<UUID> hidden);

  interface ReadMarker {
    UUID getConversationId();

    UUID getUserId();

    UUID getLastReadMessageId();
  }
}
