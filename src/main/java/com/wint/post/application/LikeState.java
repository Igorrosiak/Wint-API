package com.wint.post.application;

import java.util.UUID;

/** The post's like counter after a like or unlike, so clients can reconcile optimistic updates. */
public record LikeState(UUID postId, int likeCount, boolean likedByMe) {
}
