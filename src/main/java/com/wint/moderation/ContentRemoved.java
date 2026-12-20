package com.wint.moderation;

import java.util.UUID;

/** A moderator upheld a report: the module that owns the content deletes it. */
public record ContentRemoved(ReportTarget type, UUID id) {
}
