package com.wint.work.domain;

import java.time.LocalDate;
import java.util.List;

public record WorkDetails(
  String role,
  String localization,
  LocalDate startDate,
  LocalDate endDate,
  List<String> tags,
  List<String> occupations
) {

  public boolean hasValidPeriod() {
    return endDate == null || !endDate.isBefore(startDate);
  }
}
