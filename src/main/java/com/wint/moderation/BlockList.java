package com.wint.moderation;

import java.util.Set;
import java.util.UUID;

/** Public API of blocking: who must not see or reach whom. Blocks work both ways. */
public interface BlockList {

  /** Users hidden from {@code viewerId}: those they blocked and those who blocked them. */
  Set<UUID> hiddenFrom(UUID viewerId);

  /** Whether either user blocked the other. */
  boolean between(UUID oneUserId, UUID otherUserId);
}
