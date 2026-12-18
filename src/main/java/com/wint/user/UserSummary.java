package com.wint.user;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

public record UserSummary(UUID id, String name, String username, @Nullable String avatarUrl) {
}
