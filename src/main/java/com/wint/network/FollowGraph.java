package com.wint.network;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/** Public API of the network module. */
public interface FollowGraph {

  /** Ids of the users {@code userId} follows. */
  List<UUID> followingIds(UUID userId);

  /** Which of {@code candidates} follow {@code userId}: bounded by the candidates, not the follower count. */
  Set<UUID> followersAmong(UUID userId, Collection<UUID> candidates);
}
