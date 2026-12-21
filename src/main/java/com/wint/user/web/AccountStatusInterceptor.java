package com.wint.user.web;

import com.wint.shared.error.NotFoundException;
import com.wint.user.AccountAccess;
import com.wint.user.UserDirectory;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpMethod;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.HandlerMapping;

/**
 * Applies account status to every endpoint in one place, so no module can forget it.
 *
 * <p>An access token lives up to 15 minutes after its account is closed. Reading that long is
 * harmless; writing is not, so each write checks the account first, one lookup by primary key.
 *
 * <p>What hangs from {@code /users/{userId}} (posts, skills, followers...) is not found while that
 * account is inactive, like the profile itself.
 */
@Component
@RequiredArgsConstructor
class AccountStatusInterceptor implements HandlerInterceptor {

  private static final Set<String> READS =
    Set.of(HttpMethod.GET.name(), HttpMethod.HEAD.name(), HttpMethod.OPTIONS.name());

  private final AccountAccess access;
  private final UserDirectory users;

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
    Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
    if (!READS.contains(request.getMethod()) && authentication != null
      && authentication.getPrincipal() instanceof Jwt jwt) {
      access.requireActive(UUID.fromString(jwt.getSubject()));
    }
    String pattern = String.valueOf(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE));
    if (pattern.startsWith("/api/v1/users/{userId}/")
      && request.getAttribute(HandlerMapping.URI_TEMPLATE_VARIABLES_ATTRIBUTE) instanceof Map<?, ?> variables) {
      requireVisible(String.valueOf(variables.get("userId")));
    }
    return true;
  }

  private void requireVisible(String userId) {
    try {
      if (!users.exists(UUID.fromString(userId))) {
        throw NotFoundException.of("User", userId);
      }
    } catch (IllegalArgumentException notAnId) {
      // Left to the controller, which answers 400 for a malformed id.
    }
  }
}
