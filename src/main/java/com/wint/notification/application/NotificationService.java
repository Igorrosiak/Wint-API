package com.wint.notification.application;

import com.wint.moderation.BlockList;
import com.wint.notification.domain.NewNotification;
import com.wint.notification.domain.Notification;
import com.wint.notification.domain.NotificationRepository;
import com.wint.notification.domain.NotificationType;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import com.wint.shared.persistence.UuidV7;
import com.wint.user.UserDirectory;
import com.wint.user.UserSummary;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NotificationService {

  private final NotificationRepository notifications;
  private final UserDirectory users;
  private final LiveEvents live;
  private final Clock clock;
  private final MeterRegistry meters;
  private final BlockList blocks;

  public NotificationService(NotificationRepository notifications, UserDirectory users, LiveEvents live, Clock clock,
    MeterRegistry meters, BlockList blocks) {
    this.blocks = blocks;
    this.notifications = notifications;
    this.users = users;
    this.live = live;
    this.clock = clock;
    this.meters = meters;
  }

  @Transactional(readOnly = true)
  public CursorPage<NotificationView> inbox(UUID recipientId, CursorRequest page) {
    var rows = notifications.findByRecipientIdAndIdLessThanOrderByIdDesc(recipientId, page.before(), page.fetchSize());
    return CursorPage.of(rows, page, Notification::getId, this::views);
  }

  @Transactional(readOnly = true)
  public UnreadCount unread(UUID recipientId) {
    return new UnreadCount(notifications.countByRecipientIdAndReadAtIsNull(recipientId));
  }

  /** Marks everything read and tells the user's other open tabs, so their badges clear too. */
  public void markAllRead(UUID recipientId) {
    if (notifications.markAllRead(recipientId, clock.instant()) > 0) {
      live.toUser(recipientId, LiveEvents.READ, new UnreadCount(0));
    }
  }

  /** Stores a notification once and pushes it to the recipient, delivered when this transaction commits. */
  void notify(UUID recipientId, UUID actorId, NotificationType type, @Nullable UUID postId,
    @Nullable UUID commentId, @Nullable String excerpt) {
    if (recipientId.equals(actorId) || blocks.between(recipientId, actorId)) {
      return;
    }
    notifications.lockInbox("inbox:" + recipientId);
    UUID id = UuidV7.next(clock);
    var created = new NewNotification(id, recipientId, actorId, type, postId, commentId, excerpt, clock.instant());
    if (!notifications.insertOnce(created)) {
      return;
    }
    meters.counter("wint.notifications.created", "type", type.name()).increment();
    notifications.findById(id).flatMap(row -> views(List.of(row)).stream().findFirst())
      .ifPresent(view -> live.toUser(recipientId, LiveEvents.NOTIFICATION,
        new LiveNotification(view, notifications.countByRecipientIdAndReadAtIsNull(recipientId))));
  }

  private List<NotificationView> views(List<Notification> rows) {
    Map<UUID, UserSummary> actors = users.findSummaries(rows.stream().map(Notification::getActorId).toList());
    return rows.stream()
      .map(row -> {
        UserSummary actor = actors.get(row.getActorId());
        return actor == null ? null : new NotificationView(row.getId(), row.getType(), actor, row.getPostId(),
          row.getCommentId(), row.getExcerpt(), row.getCreatedAt(), row.isRead());
      })
      .filter(Objects::nonNull)
      .toList();
  }
}
