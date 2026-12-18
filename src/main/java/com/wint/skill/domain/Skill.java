package com.wint.skill.domain;

import com.wint.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@Entity
@Table(name = "skills")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Skill extends BaseEntity {

  @Column(name = "user_id", nullable = false, updatable = false)
  private UUID ownerId;

  @Column(nullable = false, length = 80)
  private String name;

  @Column(nullable = false, length = 500)
  private String description;

  @Column(nullable = false, length = 80)
  private String icon;

  public static Skill create(UUID ownerId, String name, String description, String icon) {
    Skill skill = new Skill();
    skill.ownerId = ownerId;
    skill.update(name, description, icon);
    return skill;
  }

  public void update(String name, String description, String icon) {
    this.name = name;
    this.description = description;
    this.icon = icon;
  }
}
