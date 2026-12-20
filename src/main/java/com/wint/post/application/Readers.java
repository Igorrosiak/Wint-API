package com.wint.post.application;

import com.wint.moderation.BlockList;
import com.wint.shared.error.ForbiddenException;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/** What blocks mean for posts: hidden both ways, and no likes or comments across a block. */
@Component
@RequiredArgsConstructor
class Readers {

  private final BlockList blocks;

  /** Authors whose posts and comments {@code readerId} must not see; none for anonymous readers. */
  Set<UUID> hiddenAuthors(@Nullable UUID readerId) {
    return readerId == null ? Set.of() : blocks.hiddenFrom(readerId);
  }

  void requireNotBlocked(UUID userId, UUID authorId) {
    if (!userId.equals(authorId) && blocks.between(userId, authorId)) {
      throw new ForbiddenException("moderation.blocked", "You cannot interact with this user");
    }
  }
}
