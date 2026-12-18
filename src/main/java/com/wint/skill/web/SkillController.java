package com.wint.skill.web;

import com.wint.shared.security.CurrentUserId;
import com.wint.skill.application.SkillRequest;
import com.wint.skill.application.SkillResponse;
import com.wint.skill.application.SkillService;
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
class SkillController {

  private final SkillService skillService;

  @GetMapping("/api/v1/users/{userId}/skills")
  List<SkillResponse> listByUser(@PathVariable UUID userId) {
    return skillService.listByOwner(userId);
  }

  @PostMapping("/api/v1/skills")
  @ResponseStatus(HttpStatus.CREATED)
  SkillResponse create(@CurrentUserId UUID userId, @RequestBody @Valid SkillRequest request) {
    return skillService.create(userId, request);
  }

  @PutMapping("/api/v1/skills/{id}")
  SkillResponse update(
    @PathVariable UUID id, @CurrentUserId UUID userId, @RequestBody @Valid SkillRequest request
  ) {
    return skillService.update(id, userId, request);
  }

  @DeleteMapping("/api/v1/skills/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void delete(@PathVariable UUID id, @CurrentUserId UUID userId) {
    skillService.delete(id, userId);
  }
}
