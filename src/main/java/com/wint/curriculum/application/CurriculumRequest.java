package com.wint.curriculum.application;

import com.wint.shared.validation.WebUrls;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

public record CurriculumRequest(
  @NotBlank @Size(max = 80) String name,
  @NotBlank @Size(max = 80) String tag,
  @NotBlank @URL(regexp = WebUrls.HTTPS) @Size(max = 2048) String image
) {
}
