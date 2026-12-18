package com.wint.work.application;

import com.wint.work.domain.WorkDetails;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.List;

public record WorkRequest(
  @NotBlank @Size(max = 120) String role,
  @NotBlank @Size(max = 120) String localization,
  @NotNull @PastOrPresent LocalDate startDate,
  @PastOrPresent LocalDate endDate,
  @NotNull @Size(max = 20) List<@NotBlank @Size(max = 40) String> tags,
  @NotNull @Size(max = 20) List<@NotBlank @Size(max = 300) String> occupations
) {

  WorkDetails toDetails() {
    return new WorkDetails(role, localization, startDate, endDate, tags, occupations);
  }
}
