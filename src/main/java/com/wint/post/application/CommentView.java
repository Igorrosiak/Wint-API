package com.wint.post.application;

import com.wint.user.UserSummary;
import java.time.Instant;
import java.util.UUID;

public record CommentView(UUID id, UUID postId, UserSummary author, String content, Instant createdAt) {
}
