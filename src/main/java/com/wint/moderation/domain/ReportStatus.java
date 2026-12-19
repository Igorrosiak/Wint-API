package com.wint.moderation.domain;

public enum ReportStatus {
  /** Waiting for a moderator. */
  OPEN,
  /** Reviewed; nothing was wrong. */
  DISMISSED,
  /** Reviewed; the content was removed. */
  UPHELD
}
