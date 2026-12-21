package com.wint.network.application;

import com.wint.moderation.BlockList;
import com.wint.moderation.UserBlocked;
import com.wint.network.UserFollowed;
import com.wint.network.domain.Follow;
import com.wint.network.domain.FollowRepository;
import com.wint.shared.error.BusinessRuleException;
import com.wint.shared.error.ForbiddenException;
import com.wint.shared.error.NotFoundException;
import com.wint.shared.pagination.CursorPage;
import com.wint.shared.pagination.CursorRequest;
import com.wint.shared.persistence.UuidV7;
import com.wint.user.UserDirectory;
import com.wint.user.UserSummary;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class NetworkService {

  private final FollowRepository follows;
  private final UserDirectory users;
  private final ApplicationEventPublisher events;
  private final BlockList blocks;
  private final Clock clock;
  private final Counter followsCreated;

  public NetworkService(FollowRepository follows, UserDirectory users, ApplicationEventPublisher events,
    BlockList blocks, Clock clock, MeterRegistry meters) {
    this.events = events;
    this.blocks = blocks;
    this.clock = clock;
    this.follows = follows;
    this.users = users;
    this.followsCreated = meters.counter("wint.follows.created");
  }

  /** Idempotent: following someone twice is not an error. */
  public void follow(UUID followerId, UUID followeeId) {
    if (followerId.equals(followeeId)) {
      throw new BusinessRuleException("follow.self", "You cannot follow yourself");
    }
    if (!users.exists(followeeId)) {
      throw NotFoundException.of("User", followeeId);
    }
    if (blocks.between(followerId, followeeId)) {
      throw new ForbiddenException("moderation.blocked", "You cannot interact with this user");
    }
    if (follows.insertOnce(UuidV7.next(clock), followerId, followeeId) > 0) {
      followsCreated.increment();
      events.publishEvent(new UserFollowed(followerId, followeeId));
    }
  }

  public void unfollow(UUID followerId, UUID followeeId) {
    follows.unfollow(followerId, followeeId);
  }

  /** A block ends any follow between the two users, in both directions. */
  @ApplicationModuleListener
  void on(UserBlocked event) {
    follows.unfollow(event.blockerId(), event.blockedId());
    follows.unfollow(event.blockedId(), event.blockerId());
  }

  @Transactional(readOnly = true)
  public FollowStats stats(UUID userId, @Nullable UUID currentUserId) {
    boolean followedByMe = currentUserId != null && follows.existsByFollowerIdAndFolloweeId(currentUserId, userId);
    return new FollowStats(follows.countByFolloweeId(userId), follows.countByFollowerId(userId), followedByMe);
  }

  @Transactional(readOnly = true)
  public CursorPage<UserSummary> followers(UUID userId, CursorRequest page) {
    var rows = follows.findByFolloweeIdAndIdLessThanOrderByIdDesc(userId, page.before(), page.fetchSize());
    return CursorPage.of(rows, page, Follow::getId, found -> summaries(found, Follow::getFollowerId));
  }

  @Transactional(readOnly = true)
  public CursorPage<UserSummary> following(UUID userId, CursorRequest page) {
    var rows = follows.findByFollowerIdAndIdLessThanOrderByIdDesc(userId, page.before(), page.fetchSize());
    return CursorPage.of(rows, page, Follow::getId, found -> summaries(found, Follow::getFolloweeId));
  }

  /** Ranked suggestions, topped up with the newest members while the network is still small. */
  @Transactional(readOnly = true)
  public List<UserSummary> suggestions(UUID userId, int limit) {
    List<UUID> ranked = follows.suggestFor(userId, limit);
    Set<UUID> hidden = blocks.hiddenFrom(userId);
    Set<UUID> excluded = new HashSet<>(follows.findFolloweeIds(userId));
    excluded.add(userId);
    excluded.addAll(ranked);
    excluded.addAll(hidden);
    Map<UUID, UserSummary> summaries = users.findSummaries(ranked);
    Stream<UserSummary> rankedUsers = ranked.stream().filter(id -> !hidden.contains(id)).map(summaries::get)
      .filter(Objects::nonNull);
    Stream<UserSummary> newest = users.findNewest(limit + excluded.size()).stream()
      .filter(user -> !excluded.contains(user.id()));
    return Stream.concat(rankedUsers, newest).limit(limit).toList();
  }

  private List<UserSummary> summaries(List<Follow> rows, Function<Follow, UUID> userOf) {
    List<UUID> ids = rows.stream().map(userOf).toList();
    Map<UUID, UserSummary> found = users.findSummaries(ids);
    return ids.stream().map(found::get).filter(Objects::nonNull).toList();
  }
}
