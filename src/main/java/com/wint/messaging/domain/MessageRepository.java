package com.wint.messaging.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<Message, UUID> {

  List<Message> findByConversationIdAndIdLessThanOrderByIdDesc(UUID conversationId, UUID before, Limit limit);
}
