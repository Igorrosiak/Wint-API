package com.wint.curriculum.domain;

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
@Table(name = "curriculums")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Curriculum extends BaseEntity {

  @Column(name = "user_id", nullable = false, updatable = false)
  private UUID ownerId;

  @Column(nullable = false, length = 80)
  private String name;

  @Column(nullable = false, length = 80)
  private String tag;

  @Column(nullable = false, length = 2048)
  private String image;

  public static Curriculum create(UUID ownerId, String name, String tag, String image) {
    Curriculum curriculum = new Curriculum();
    curriculum.ownerId = ownerId;
    curriculum.update(name, tag, image);
    return curriculum;
  }

  public void update(String name, String tag, String image) {
    this.name = name;
    this.tag = tag;
    this.image = image;
  }
}
