package com.wint.post.application;

import com.wint.post.domain.Post;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PostRequest(@NotBlank @Size(max = Post.MAX_LENGTH) String content) {
}
