package com.wint.work.web;

import com.wint.shared.security.CurrentUserId;
import com.wint.work.application.WorkRequest;
import com.wint.work.application.WorkResponse;
import com.wint.work.application.WorkService;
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
class WorkController {

  private final WorkService workService;

  @GetMapping("/api/v1/users/{userId}/works")
  List<WorkResponse> listByUser(@PathVariable UUID userId) {
    return workService.listByOwner(userId);
  }

  @PostMapping("/api/v1/works")
  @ResponseStatus(HttpStatus.CREATED)
  WorkResponse create(@CurrentUserId UUID userId, @RequestBody @Valid WorkRequest request) {
    return workService.create(userId, request);
  }

  @PutMapping("/api/v1/works/{id}")
  WorkResponse update(
    @PathVariable UUID id, @CurrentUserId UUID userId, @RequestBody @Valid WorkRequest request
  ) {
    return workService.update(id, userId, request);
  }

  @DeleteMapping("/api/v1/works/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void delete(@PathVariable UUID id, @CurrentUserId UUID userId) {
    workService.delete(id, userId);
  }
}
