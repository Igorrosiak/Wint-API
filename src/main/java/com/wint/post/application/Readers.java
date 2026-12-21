package com.wint.post.application;

import com.wint.moderation.BlockList;
import com.wint.post.domain.Post;
import com.wint.shared.error.ForbiddenException;
import com.wint.shared.error.NotFoundException;
import com.wint.user.UserDirectory;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

/** Who may see and touch a post: not across a block, nor while reports or its author's status hide it. */
@Component
@RequiredArgsConstructor
class Readers {

  private final BlockList blocks;
  private final UserDirectory users;

  /** Authors whose posts and comments {@code readerId} must not see; none for anonymous readers. */
  Set<UUID> hiddenAuthors(@Nullable UUID readerId) {
    return readerId == null ? Set.of() : blocks.hiddenFrom(readerId);
  }

  /** Not found while the post, or its author's account, is out of sight for this reader. */
  void requireVisible(Post post, @Nullable UUID readerId) {
    if (post.isHiddenFrom(readerId) || !users.exists(post.getAuthorId())) {
      throw NotFoundException.of("Post", post.getId());
    }
  }

  void requireNotBlocked(UUID userId, UUID authorId) {
    if (!userId.equals(authorId) && blocks.between(userId, authorId)) {
      throw new ForbiddenException("moderation.blocked", "You cannot interact with this user");
    }
  }
}
