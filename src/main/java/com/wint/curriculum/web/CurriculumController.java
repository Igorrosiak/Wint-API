package com.wint.curriculum.web;

import com.wint.shared.security.CurrentUserId;
import com.wint.curriculum.application.CurriculumRequest;
import com.wint.curriculum.application.CurriculumResponse;
import com.wint.curriculum.application.CurriculumService;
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
class CurriculumController {

  private final CurriculumService curriculumService;

  @GetMapping("/api/v1/users/{userId}/curriculums")
  List<CurriculumResponse> listByUser(@PathVariable UUID userId) {
    return curriculumService.listByOwner(userId);
  }

  @PostMapping("/api/v1/curriculums")
  @ResponseStatus(HttpStatus.CREATED)
  CurriculumResponse create(@CurrentUserId UUID userId, @RequestBody @Valid CurriculumRequest request) {
    return curriculumService.create(userId, request);
  }

  @PutMapping("/api/v1/curriculums/{id}")
  CurriculumResponse update(
    @PathVariable UUID id, @CurrentUserId UUID userId, @RequestBody @Valid CurriculumRequest request
  ) {
    return curriculumService.update(id, userId, request);
  }

  @DeleteMapping("/api/v1/curriculums/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void delete(@PathVariable UUID id, @CurrentUserId UUID userId) {
    curriculumService.delete(id, userId);
  }
}
