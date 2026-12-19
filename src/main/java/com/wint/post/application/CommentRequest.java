package com.wint.post.application;

import com.wint.post.domain.Comment;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentRequest(@NotBlank @Size(max = Comment.MAX_LENGTH) String content) {
}
