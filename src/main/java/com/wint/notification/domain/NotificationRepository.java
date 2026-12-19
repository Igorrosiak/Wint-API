package com.wint.notification.domain;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, UUID>, NotificationWriter {

  List<Notification> findByRecipientIdAndIdLessThanOrderByIdDesc(UUID recipientId, UUID before, Limit limit);

  long countByRecipientIdAndReadAtIsNull(UUID recipientId);

  @Modifying
  @Query("update Notification n set n.readAt = :now where n.recipientId = :recipientId and n.readAt is null")
  int markAllRead(@Param("recipientId") UUID recipientId, @Param("now") Instant now);
}
