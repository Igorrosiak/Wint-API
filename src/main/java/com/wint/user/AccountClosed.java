package com.wint.user;

import java.util.UUID;

/** Published when an account is deactivated or suspended, so its sessions end with it. */
public record AccountClosed(UUID userId) {
}
