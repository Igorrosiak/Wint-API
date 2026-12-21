package com.wint.notification.domain;

import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

/**
 * JDBC, not JPQL: the insert is conditional and conflict-tolerant, which JPA cannot express.
 * The existence checks lock the post and comment ({@code for key share}, what the foreign key
 * takes anyway): a delete in flight is waited for and then seen, so a target deleted meanwhile
 * means no notification, not a foreign key error that would leave the event in the outbox.
 */
@RequiredArgsConstructor
class NotificationWriterImpl implements NotificationWriter {

  private static final String INSERT = """
    insert into notifications (id, recipient_id, actor_id, type, post_id, comment_id, excerpt, created_at)
    select :id, :recipientId, :actorId, :type, :postId, :commentId, :excerpt, :createdAt
    where (cast(:postId as uuid) is null
        or exists (select 1 from posts p where p.id = :postId for key share))
      and (cast(:commentId as uuid) is null
        or exists (select 1 from comments c where c.id = :commentId for key share))
    on conflict on constraint notifications_once do nothing
    """;

  private final NamedParameterJdbcTemplate jdbc;

  @Override
  public boolean insertOnce(NewNotification notification) {
    var params = new MapSqlParameterSource()
      .addValue("id", notification.id(), Types.OTHER)
      .addValue("recipientId", notification.recipientId(), Types.OTHER)
      .addValue("actorId", notification.actorId(), Types.OTHER)
      .addValue("type", notification.type().name(), Types.VARCHAR)
      .addValue("postId", notification.postId(), Types.OTHER)
      .addValue("commentId", notification.commentId(), Types.OTHER)
      .addValue("excerpt", notification.excerpt(), Types.VARCHAR)
      .addValue("createdAt", OffsetDateTime.ofInstant(notification.createdAt(), ZoneOffset.UTC),
        Types.TIMESTAMP_WITH_TIMEZONE);
    return jdbc.update(INSERT, params) > 0;
  }
}
