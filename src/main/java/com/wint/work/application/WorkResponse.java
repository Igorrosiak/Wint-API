package com.wint.work.application;

import com.wint.work.domain.Work;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public record WorkResponse(
  UUID id,
  UUID ownerId,
  String role,
  String localization,
  LocalDate startDate,
  LocalDate endDate,
  List<String> tags,
  List<String> occupations
) {

  static WorkResponse from(Work work) {
    return new WorkResponse(
      work.getId(), work.getOwnerId(), work.getRole(), work.getLocalization(),
      work.getStartDate(), work.getEndDate(), List.copyOf(work.getTags()), List.copyOf(work.getOccupations())
    );
  }
}
