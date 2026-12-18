package com.wint.auth.web;

import com.wint.auth.application.AuthService;
import com.wint.auth.application.AuthSession;
import com.wint.auth.application.LoginRequest;
import com.wint.shared.security.SecurityProperties;
import com.wint.user.UserAccount;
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
  ResponseEntity<TokenResponse> login(@RequestBody @Valid LoginRequest request) {
    return withSession(authService.login(request));
  }

  @PostMapping("/refresh")
  ResponseEntity<TokenResponse> refresh(@CookieValue(name = "${wint.security.refresh-token.cookie-name}",
    required = false) String refreshToken) {
    return withSession(authService.refresh(refreshToken));
  }

  @PostMapping("/logout")
  ResponseEntity<Void> logout(@CookieValue(name = "${wint.security.refresh-token.cookie-name}",
    required = false) String refreshToken) {
    authService.logout(refreshToken);
    return ResponseEntity.noContent()
      .header(HttpHeaders.SET_COOKIE, refreshCookie("", Duration.ZERO).toString())
      .build();
  }

  private ResponseEntity<TokenResponse> withSession(AuthSession session) {
    var body = new TokenResponse(
      session.accessToken(), "Bearer", session.accessTokenTtl().toSeconds(), session.user()
    );
    return ResponseEntity.ok()
      .header(HttpHeaders.SET_COOKIE, refreshCookie(session.refreshToken(), session.refreshTokenTtl()).toString())
      .body(body);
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
