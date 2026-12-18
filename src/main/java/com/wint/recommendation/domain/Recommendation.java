package com.wint.recommendation.domain;

import com.wint.shared.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/** A testimonial written by one user (author) about another (recipient). */
@Getter
@Entity
@Table(name = "recommendations")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Recommendation extends BaseEntity {

  @Column(name = "recipient_id", nullable = false, updatable = false)
  private UUID recipientId;

  @Column(name = "author_id", nullable = false, updatable = false)
  private UUID authorId;

  @Column(nullable = false, length = 2000)
  private String description;

  @Column(nullable = false, length = 120)
  private String relationship;

  public static Recommendation write(UUID authorId, UUID recipientId, String description, String relationship) {
    Recommendation recommendation = new Recommendation();
    recommendation.authorId = authorId;
    recommendation.recipientId = recipientId;
    recommendation.edit(description, relationship);
    return recommendation;
  }

  public void edit(String description, String relationship) {
    this.description = description;
    this.relationship = relationship;
  }

  public boolean isAuthoredBy(UUID userId) {
    return authorId.equals(userId);
  }

  public boolean isAddressedTo(UUID userId) {
    return recipientId.equals(userId);
  }
}
