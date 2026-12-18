package com.wint.user;

import java.util.UUID;

public record UserSummary(UUID id, String name, String username) {
}
