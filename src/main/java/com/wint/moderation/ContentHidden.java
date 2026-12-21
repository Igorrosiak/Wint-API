package com.wint.moderation;

import java.util.UUID;

/**
 * Whether reported content is out of sight while it waits for a moderator: hidden once enough
 * people report it, shown again if the moderator keeps it.
 */
public record ContentHidden(ReportTarget type, UUID id, boolean hidden) {
}
