package com.wint.auth.application;

import com.wint.auth.domain.RefreshToken;
import com.wint.auth.domain.RefreshTokenRepository;
import com.wint.shared.error.UnauthorizedException;
import com.wint.shared.security.SecurityProperties;
import com.wint.user.PasswordChanged;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
class RefreshTokenService {

  private static final SecureRandom RANDOM = new SecureRandom();

  private final RefreshTokenRepository tokens;
  private final SecurityProperties properties;
  private final Clock clock;

  record Issued(UUID userId, String rawToken) {
  }

  Issued issueNewFamily(UUID userId) {
    return issue(userId, UUID.randomUUID());
  }

  /** Exchanges a valid token for a new one. Reusing a spent token revokes its whole family. */
  @Transactional(noRollbackFor = UnauthorizedException.class)
  Issued rotate(String rawToken) {
    RefreshToken current = tokens.findByTokenHash(hash(rawToken))
      .orElseThrow(() -> new UnauthorizedException("auth.refresh-invalid", "Invalid refresh token"));
    Instant now = clock.instant();
    if (current.isRevoked()) {
      tokens.revokeFamily(current.getFamilyId(), now);
      throw new UnauthorizedException("auth.refresh-reused", "Refresh token reuse detected; please sign in again");
    }
    if (current.isExpired(now)) {
      throw new UnauthorizedException("auth.refresh-expired", "Refresh token expired");
    }
    current.revoke(now);
    return issue(current.getUserId(), current.getFamilyId());
  }

  void revokeFamilyOf(String rawToken) {
    tokens.findByTokenHash(hash(rawToken))
      .ifPresent(token -> tokens.revokeFamily(token.getFamilyId(), clock.instant()));
  }

  @EventListener
  void onPasswordChanged(PasswordChanged event) {
    tokens.revokeAllOfUser(event.userId(), clock.instant());
  }

  @Scheduled(cron = "${wint.security.refresh-token.cleanup-cron:0 0 3 * * *}")
  void purgeExpired() {
    tokens.deleteExpiredBefore(clock.instant());
  }

  private Issued issue(UUID userId, UUID familyId) {
    byte[] bytes = new byte[32];
    RANDOM.nextBytes(bytes);
    String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    Instant now = clock.instant();
    tokens.save(RefreshToken.issue(userId, familyId, hash(raw), now, now.plus(properties.refreshToken().ttl())));
    return new Issued(userId, raw);
  }

  private static String hash(String rawToken) {
    try {
      byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawToken.getBytes(StandardCharsets.UTF_8));
      return HexFormat.of().formatHex(digest);
    } catch (NoSuchAlgorithmException impossible) {
      throw new IllegalStateException("SHA-256 is always available", impossible);
    }
  }
}
