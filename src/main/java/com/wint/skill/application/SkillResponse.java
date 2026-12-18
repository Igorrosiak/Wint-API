package com.wint.skill.application;

import com.wint.skill.domain.Skill;
import java.util.UUID;

public record SkillResponse(UUID id, UUID ownerId, String name, String description, String icon) {

  static SkillResponse from(Skill skill) {
    return new SkillResponse(
      skill.getId(), skill.getOwnerId(), skill.getName(), skill.getDescription(), skill.getIcon()
    );
  }
}
