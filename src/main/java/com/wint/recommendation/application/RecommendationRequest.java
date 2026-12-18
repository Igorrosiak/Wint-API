package com.wint.recommendation.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RecommendationRequest(
  @NotBlank @Size(max = 2000) String description,
  @NotBlank @Size(max = 120) String relationship
) {
}
