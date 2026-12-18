package com.wint.user;

import java.util.UUID;

/** Published when a user changes their password, so other modules can drop existing sessions. */
public record PasswordChanged(UUID userId) {
}
