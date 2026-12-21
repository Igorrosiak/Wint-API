package com.wint.recommendation.application;

import com.wint.recommendation.domain.Recommendation;
import com.wint.recommendation.domain.RecommendationRepository;
import com.wint.shared.error.BusinessRuleException;
import com.wint.shared.error.ConflictException;
import com.wint.shared.error.ForbiddenException;
import com.wint.shared.error.NotFoundException;
import com.wint.user.UserDirectory;
import com.wint.user.UserSummary;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class RecommendationService {

  private final RecommendationRepository recommendations;
  private final UserDirectory users;

  @Transactional(readOnly = true)
  public List<RecommendationResponse> listFor(UUID recipientId) {
    List<Recommendation> found = recommendations.findAllByRecipientIdOrderByCreatedAtDesc(recipientId);
    Map<UUID, UserSummary> authors = users.findSummaries(found.stream().map(Recommendation::getAuthorId).toList());
    return found.stream().filter(r -> authors.containsKey(r.getAuthorId()))
      .map(r -> RecommendationResponse.from(r, authors.get(r.getAuthorId()))).toList();
  }

  public RecommendationResponse write(UUID authorId, UUID recipientId, RecommendationRequest request) {
    if (authorId.equals(recipientId)) {
      throw new BusinessRuleException("recommendation.self", "You cannot recommend yourself");
    }
    if (!users.exists(recipientId)) {
      throw NotFoundException.of("User", recipientId);
    }
    if (recommendations.existsByAuthorIdAndRecipientId(authorId, recipientId)) {
      throw new ConflictException("recommendation.duplicate", "You have already recommended this user");
    }
    var saved = recommendations.save(
      Recommendation.write(authorId, recipientId, request.description(), request.relationship())
    );
    return withAuthor(saved);
  }

  public RecommendationResponse edit(UUID id, UUID currentUserId, RecommendationRequest request) {
    Recommendation recommendation = load(id);
    if (!recommendation.isAuthoredBy(currentUserId)) {
      throw new ForbiddenException("recommendation.edit-forbidden", "Only the author can edit a recommendation");
    }
    recommendation.edit(request.description(), request.relationship());
    return withAuthor(recommendation);
  }

  /** The author can withdraw a recommendation, and the recipient can remove it from their profile. */
  public void delete(UUID id, UUID currentUserId) {
    Recommendation recommendation = load(id);
    if (!recommendation.isAuthoredBy(currentUserId) && !recommendation.isAddressedTo(currentUserId)) {
      throw new ForbiddenException("recommendation.delete-forbidden",
        "Only the author or the recipient can delete a recommendation");
    }
    recommendations.delete(recommendation);
  }

  private RecommendationResponse withAuthor(Recommendation recommendation) {
    UserSummary author = users.findSummaries(List.of(recommendation.getAuthorId())).get(recommendation.getAuthorId());
    return RecommendationResponse.from(recommendation, author);
  }

  private Recommendation load(UUID id) {
    return recommendations.findById(id).orElseThrow(() -> NotFoundException.of("Recommendation", id));
  }
}
