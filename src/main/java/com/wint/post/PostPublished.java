package com.wint.post;

import java.util.UUID;

/** A new post exists. Published in the transaction that saved it. */
public record PostPublished(UUID postId, UUID authorId) {
}
