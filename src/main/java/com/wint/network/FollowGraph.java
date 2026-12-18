package com.wint.network;

import java.util.List;
import java.util.UUID;

/** Public API of the network module. */
public interface FollowGraph {

  /** Ids of the users {@code userId} follows. */
  List<UUID> followingIds(UUID userId);
}
