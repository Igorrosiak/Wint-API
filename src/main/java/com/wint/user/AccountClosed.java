package com.wint.user;

import java.util.UUID;

/** Published when an account is deactivated, set to be deleted or suspended, so its sessions end with it. */
public record AccountClosed(UUID userId) {
}
