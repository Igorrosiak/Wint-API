package com.wint.post;

import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * Someone was {@code @mentioned} in a post, or in a comment when {@code commentId} is set.
 * {@code mentionedIds} never holds the author. Published again when an edit keeps the mention:
 * consumers must be idempotent.
 */
public record PeopleMentioned(
  UUID postId, @Nullable UUID commentId, UUID authorId, List<UUID> mentionedIds, String excerpt
) {
}
