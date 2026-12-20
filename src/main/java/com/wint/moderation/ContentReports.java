package com.wint.moderation;

import java.util.UUID;

/** Public API for filing reports about content that another module owns. */
public interface ContentReports {

  /** Idempotent: reporting the same content twice keeps the first report. */
  void file(UUID reporterId, ReportedContent content, ReportRequest request);
}
