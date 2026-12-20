package com.wint.skill;

import java.util.List;
import java.util.UUID;

/** Public API of the skill module: a member's skills, in the order they added them. */
public interface SkillList {

  List<Entry> ofOwner(UUID ownerId);

  record Entry(String name, String description) {
  }
}
