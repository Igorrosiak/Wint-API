package com.wint.post;

import java.util.UUID;

public record PostCommented(UUID commentId, UUID postId, UUID postAuthorId, UUID commenterId, String commentExcerpt) {
}
