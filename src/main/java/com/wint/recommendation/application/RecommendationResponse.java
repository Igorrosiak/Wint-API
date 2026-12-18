package com.wint.recommendation.application;

import com.wint.recommendation.domain.Recommendation;
import com.wint.user.UserSummary;
import java.time.Instant;
import java.util.UUID;

public record RecommendationResponse(
  UUID id,
  UUID recipientId,
  UserSummary author,
  String description,
  String relationship,
  Instant createdAt
) {

  static RecommendationResponse from(Recommendation recommendation, UserSummary author) {
    return new RecommendationResponse(
      recommendation.getId(), recommendation.getRecipientId(), author,
      recommendation.getDescription(), recommendation.getRelationship(), recommendation.getCreatedAt()
    );
  }
}
