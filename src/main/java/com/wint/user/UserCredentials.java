package com.wint.user;

import java.util.UUID;

public record UserCredentials(UUID userId, String passwordHash, String role) {
}
