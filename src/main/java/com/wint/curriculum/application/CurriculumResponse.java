package com.wint.curriculum.application;

import com.wint.curriculum.domain.Curriculum;
import java.util.UUID;

public record CurriculumResponse(UUID id, UUID ownerId, String name, String tag, String image) {

  static CurriculumResponse from(Curriculum curriculum) {
    return new CurriculumResponse(
      curriculum.getId(), curriculum.getOwnerId(), curriculum.getName(), curriculum.getTag(), curriculum.getImage()
    );
  }
}
