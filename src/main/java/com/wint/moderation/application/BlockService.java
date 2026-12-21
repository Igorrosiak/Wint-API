package com.wint.moderation.application;

import com.wint.moderation.BlockList;
import com.wint.moderation.UserBlocked;
import com.wint.moderation.domain.Block;
import com.wint.moderation.domain.BlockRepository;
import com.wint.shared.error.BusinessRuleException;
import com.wint.shared.error.NotFoundException;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import com.wint.shared.persistence.UuidV7;
import com.wint.user.UserDirectory;
import com.wint.user.UserSummary;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Blocking is silent and mutual: the blocked user is not told, and neither side sees the other's
 * posts, comments or notifications, nor can follow or interact with the other.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class BlockService implements BlockList {

  private final BlockRepository blocks;
  private final UserDirectory users;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  /** Idempotent. Any follow between the two is removed. */
  public void block(UUID blockerId, UUID blockedId) {
    if (blockerId.equals(blockedId)) {
      throw new BusinessRuleException("block.self", "You cannot block yourself");
    }
    if (!users.exists(blockedId)) {
      throw NotFoundException.of("User", blockedId);
    }
    if (blocks.insertOnce(UuidV7.next(clock), blockerId, blockedId) > 0) {
      events.publishEvent(new UserBlocked(blockerId, blockedId));
    }
  }

  public void unblock(UUID blockerId, UUID blockedId) {
    blocks.unblock(blockerId, blockedId);
  }

  @Transactional(readOnly = true)
  public BlockStatus status(UUID blockerId, UUID userId) {
    return new BlockStatus(blocks.existsByBlockerIdAndBlockedId(blockerId, userId));
  }

  /** The users {@code blockerId} blocked, most recent first. */
  @Transactional(readOnly = true)
  public CursorPage<UserSummary> blocked(UUID blockerId, CursorRequest page) {
    var rows = blocks.findByBlockerIdAndIdLessThanOrderByIdDesc(blockerId, page.before(), page.fetchSize());
    return CursorPage.of(rows, page, Block::getId, found -> {
      List<UUID> ids = found.stream().map(Block::getBlockedId).toList();
      Map<UUID, UserSummary> summaries = users.findSummaries(ids);
      return ids.stream().map(summaries::get).filter(Objects::nonNull).toList();
    });
  }

  @Override
  @Transactional(readOnly = true)
  public Set<UUID> hiddenFrom(UUID viewerId) {
    return new HashSet<>(blocks.findHiddenFrom(viewerId));
  }

  @Override
  @Transactional(readOnly = true)
  public boolean between(UUID oneUserId, UUID otherUserId) {
    return blocks.existsBetween(oneUserId, otherUserId);
  }
}
