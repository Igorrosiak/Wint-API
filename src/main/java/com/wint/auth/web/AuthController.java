package com.wint.auth.web;

import com.wint.auth.application.AuthService;
import com.wint.auth.application.AuthSession;
import com.wint.auth.application.LoginRequest;
import com.wint.shared.security.SecurityProperties;
import com.wint.user.UserAccount;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(AuthController.BASE_PATH)
@RequiredArgsConstructor
class AuthController {

  static final String BASE_PATH = "/api/v1/auth";

  private final AuthService authService;
  private final SecurityProperties properties;

  record TokenResponse(String accessToken, String tokenType, long expiresIn, UserAccount user) {
  }

  @PostMapping("/login")
  TokenResponse login(@RequestBody @Valid LoginRequest request, HttpServletResponse response) {
    return withSession(authService.login(request), response);
  }

  @PostMapping("/refresh")
  TokenResponse refresh(@CookieValue(name = "${wint.security.refresh-token.cookie-name}",
    required = false) String refreshToken, HttpServletResponse response) {
    return withSession(authService.refresh(refreshToken), response);
  }

  @PostMapping("/logout")
  ResponseEntity<Void> logout(@CookieValue(name = "${wint.security.refresh-token.cookie-name}",
    required = false) String refreshToken, HttpServletResponse response) {
    authService.logout(refreshToken);
    addCookie(response, refreshCookie("", Duration.ZERO));
    return ResponseEntity.noContent().build();
  }

  private TokenResponse withSession(AuthSession session, HttpServletResponse response) {
    addCookie(response, refreshCookie(session.refreshToken(), session.refreshTokenTtl()));
    return new TokenResponse(
      session.accessToken(), "Bearer", session.accessTokenTtl().toSeconds(), session.user()
    );
  }

  /**
   * Appends rather than sets: the security filter chain may already have added the CSRF cookie,
   * and a {@code ResponseEntity} header would replace it.
   */
  private static void addCookie(HttpServletResponse response, ResponseCookie cookie) {
    response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
  }

  private ResponseCookie refreshCookie(String value, Duration maxAge) {
    return ResponseCookie.from(properties.refreshToken().cookieName(), value)
      .httpOnly(true)
      .secure(properties.refreshToken().cookieSecure())
      .sameSite("Strict")
      .path(BASE_PATH)
      .maxAge(maxAge)
      .build();
  }
}
