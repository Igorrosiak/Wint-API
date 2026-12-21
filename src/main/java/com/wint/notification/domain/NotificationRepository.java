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

  /**
   * Held until the transaction ends. Without it, two notifications arriving together each count
   * only themselves, and the badge the recipient sees stops one short.
   */
  @Query(nativeQuery = true, value = "select 1 from pg_advisory_xact_lock(hashtextextended(:inbox, 0))")
  Integer lockInbox(@Param("inbox") String inbox);

  @Modifying
  @Query("update Notification n set n.readAt = :now where n.recipientId = :recipientId and n.readAt is null")
  int markAllRead(@Param("recipientId") UUID recipientId, @Param("now") Instant now);
}
