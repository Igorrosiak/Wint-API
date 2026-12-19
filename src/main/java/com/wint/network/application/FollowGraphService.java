package com.wint.network.application;

import com.wint.network.FollowGraph;
import com.wint.network.domain.FollowRepository;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
class FollowGraphService implements FollowGraph {

  private final FollowRepository follows;

  @Override
  public List<UUID> followingIds(UUID userId) {
    return follows.findFolloweeIds(userId);
  }

  @Override
  public Set<UUID> followersAmong(UUID userId, Collection<UUID> candidates) {
    return candidates.isEmpty() ? Set.of() : new HashSet<>(follows.findFollowersAmong(userId, candidates));
  }
}
