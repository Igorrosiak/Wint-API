package com.wint.post;

import java.util.UUID;

/** Someone liked a post for the first time (repeated likes are not events). */
public record PostLiked(UUID postId, UUID postAuthorId, UUID likerId, String postExcerpt) {
}
