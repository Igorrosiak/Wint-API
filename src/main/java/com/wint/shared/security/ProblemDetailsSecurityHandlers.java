package com.wint.shared.security;

import com.wint.shared.error.ProblemResponseWriter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.server.resource.web.BearerTokenAuthenticationEntryPoint;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.csrf.CsrfException;

/**
 * 401 and 403 raised by the filter chain, as Problem Details. The bearer-token handlers still set
 * the RFC 6750 {@code WWW-Authenticate} header; this class only adds the body.
 */
final class ProblemDetailsSecurityHandlers implements AuthenticationEntryPoint, AccessDeniedHandler {

  private final BearerTokenAuthenticationEntryPoint bearerEntryPoint = new BearerTokenAuthenticationEntryPoint();
  private final BearerTokenAccessDeniedHandler bearerAccessDenied = new BearerTokenAccessDeniedHandler();
  private final ProblemResponseWriter problems;

  ProblemDetailsSecurityHandlers(ProblemResponseWriter problems) {
    this.problems = problems;
  }

  @Override
  public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
    throws IOException {
    bearerEntryPoint.commence(request, response, ex);
    problems.write(request, response, HttpStatus.UNAUTHORIZED, "unauthorized",
      "A valid access token is required");
  }

  @Override
  public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
    throws IOException {
    if (ex instanceof CsrfException) {
      problems.write(request, response, HttpStatus.FORBIDDEN, "csrf", "Missing or invalid CSRF token");
      return;
    }
    bearerAccessDenied.handle(request, response, ex);
    problems.write(request, response, HttpStatus.FORBIDDEN, "forbidden", "Access is denied");
  }
}
