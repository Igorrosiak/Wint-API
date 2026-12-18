package com.wint.shared.error;

import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;

/** Builds the RFC 9457 Problem Details every error response uses, wherever it is raised. */
public final class Problems {

  private static final String TYPE_PREFIX = "https://wint.dev/problems/";

  private Problems() {
  }

  public static ProblemDetail of(HttpStatus status, String type, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setType(URI.create(TYPE_PREFIX + type));
    return problem;
  }
}
