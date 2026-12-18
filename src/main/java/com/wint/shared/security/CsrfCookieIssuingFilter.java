package com.wint.shared.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.security.web.csrf.CsrfTokenRepository;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Issues a fresh CSRF token whenever the refresh cookie is (re)issued, so the browser always holds
 * a token for as long as it holds a refresh cookie. The token alone grants nothing: it is the
 * double-submit half that proves a cookie-authenticated request came from our own origin.
 */
final class CsrfCookieIssuingFilter extends OncePerRequestFilter {

  private final CsrfTokenRepository repository;
  private final RequestMatcher issuingRequests;

  CsrfCookieIssuingFilter(CsrfTokenRepository repository, RequestMatcher issuingRequests) {
    this.repository = repository;
    this.issuingRequests = issuingRequests;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
    throws ServletException, IOException {
    if (issuingRequests.matches(request)) {
      repository.saveToken(repository.generateToken(request), request, response);
    }
    chain.doFilter(request, response);
  }
}
