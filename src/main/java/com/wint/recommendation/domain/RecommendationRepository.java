package com.wint.recommendation.domain;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RecommendationRepository extends JpaRepository<Recommendation, UUID> {

  List<Recommendation> findAllByRecipientIdOrderByCreatedAtDesc(UUID recipientId);

  boolean existsByAuthorIdAndRecipientId(UUID authorId, UUID recipientId);
}
