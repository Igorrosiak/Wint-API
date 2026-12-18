package com.wint.skill.application;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SkillRequest(
  @NotBlank @Size(max = 80) String name,
  @NotBlank @Size(max = 500) String description,
  @NotBlank @Size(max = 80) String icon
) {
}
