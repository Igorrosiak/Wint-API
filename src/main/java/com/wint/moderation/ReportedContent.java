package com.wint.moderation;

import java.util.UUID;

/**
 * The content being reported, described by the module that owns it.
 *
 * @param snapshot the text as it reads now, kept for the review
 */
public record ReportedContent(ReportTarget type, UUID id, UUID ownerId, String snapshot) {
}
