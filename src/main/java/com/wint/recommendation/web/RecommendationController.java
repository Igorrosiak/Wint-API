package com.wint.recommendation.web;

import com.wint.recommendation.application.RecommendationRequest;
import com.wint.recommendation.application.RecommendationResponse;
import com.wint.recommendation.application.RecommendationService;
import com.wint.shared.security.CurrentUserId;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class RecommendationController {

  private final RecommendationService recommendationService;

  @GetMapping("/api/v1/users/{userId}/recommendations")
  List<RecommendationResponse> listForUser(@PathVariable UUID userId) {
    return recommendationService.listFor(userId);
  }

  @PostMapping("/api/v1/users/{userId}/recommendations")
  @ResponseStatus(HttpStatus.CREATED)
  RecommendationResponse write(
    @PathVariable UUID userId, @CurrentUserId UUID authorId, @RequestBody @Valid RecommendationRequest request
  ) {
    return recommendationService.write(authorId, userId, request);
  }

  @PutMapping("/api/v1/recommendations/{id}")
  RecommendationResponse edit(
    @PathVariable UUID id, @CurrentUserId UUID userId, @RequestBody @Valid RecommendationRequest request
  ) {
    return recommendationService.edit(id, userId, request);
  }

  @DeleteMapping("/api/v1/recommendations/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void delete(@PathVariable UUID id, @CurrentUserId UUID userId) {
    recommendationService.delete(id, userId);
  }
}
