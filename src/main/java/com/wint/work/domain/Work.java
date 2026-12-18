package com.wint.work.domain;

import com.wint.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** A work experience entry. A null end date means the position is current. */
@Getter
@Entity
@Table(name = "works")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Work extends BaseEntity {

  @Column(name = "user_id", nullable = false, updatable = false)
  private UUID ownerId;

  @Column(nullable = false, length = 120)
  private String role;

  @Column(nullable = false, length = 120)
  private String localization;

  @Column(name = "start_date", nullable = false)
  private LocalDate startDate;

  @Column(name = "end_date")
  private LocalDate endDate;

  @JdbcTypeCode(SqlTypes.ARRAY)
  @Column(nullable = false)
  private List<String> tags = new ArrayList<>();

  @JdbcTypeCode(SqlTypes.ARRAY)
  @Column(nullable = false)
  private List<String> occupations = new ArrayList<>();

  public static Work create(UUID ownerId, WorkDetails details) {
    Work work = new Work();
    work.ownerId = ownerId;
    work.update(details);
    return work;
  }

  public void update(WorkDetails details) {
    this.role = details.role();
    this.localization = details.localization();
    this.startDate = details.startDate();
    this.endDate = details.endDate();
    this.tags = new ArrayList<>(details.tags());
    this.occupations = new ArrayList<>(details.occupations());
  }
}
