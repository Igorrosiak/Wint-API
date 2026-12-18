package com.wint.shared.error;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;

class GlobalExceptionHandlerTest {

  private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

  @Test
  void unexpectedErrorsAreAnsweredWithoutTheirDetails() {
    ProblemDetail problem = handler.handleUnexpected(new IllegalStateException("password=hunter2 at db-01"));

    assertThat(problem.getStatus()).isEqualTo(500);
    assertThat(problem.getType()).hasToString("https://wint.dev/problems/internal");
    assertThat(problem.getDetail()).doesNotContain("hunter2", "db-01");
  }

  @Test
  void securityExceptionsAreLeftToSpringSecurity() {
    AccessDeniedException denied = new AccessDeniedException("no");

    assertThatThrownBy(() -> handler.rethrowSecurityException(denied)).isSameAs(denied);
  }
}
