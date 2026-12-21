package com.wint.work;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Public API of the work module: a member's experience, most recent first. */
public interface WorkHistory {

  List<Entry> ofOwner(UUID ownerId);

  record Entry(String role, String localization, LocalDate startDate, @Nullable LocalDate endDate,
    List<String> occupations, List<String> tags) {
  }
}
