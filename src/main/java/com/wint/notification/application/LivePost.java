package com.wint.notification.application;

import java.util.UUID;

/** Live event "post": someone the recipient follows published a post. */
public record LivePost(UUID postId, UUID authorId) {
}
