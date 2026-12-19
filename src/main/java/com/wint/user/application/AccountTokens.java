package com.wint.user.application;

import com.wint.shared.error.BusinessRuleException;
import com.wint.shared.persistence.UuidV7;
import com.wint.shared.security.OpaqueTokens;
import com.wint.user.domain.AccountToken;
import com.wint.user.domain.AccountTokenPurpose;
import com.wint.user.domain.AccountTokenRepository;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Issues and redeems the single-use tokens behind the links sent by email. */
@Component
@Transactional
@RequiredArgsConstructor
class AccountTokens {

  /** Used, expired and retired tokens are kept a while for troubleshooting, then purged. */
  private static final Duration RETENTION = Duration.ofDays(7);

  private final AccountTokenRepository tokens;
  private final Clock clock;

  /** Returns the raw token; any earlier link of the same purpose stops working. */
  String issue(UUID userId, AccountTokenPurpose purpose, Duration ttl) {
    Instant now = clock.instant();
    tokens.retireAll(userId, purpose, now);
    String raw = OpaqueTokens.generate();
    tokens.save(AccountToken.issue(UuidV7.next(clock), userId, purpose, OpaqueTokens.hash(raw), now, now.plus(ttl)));
    return raw;
  }

  /** Marks the token used and returns its owner. Unknown, used and expired tokens look the same to the caller. */
  UUID redeem(String rawToken, AccountTokenPurpose purpose) {
    Instant now = clock.instant();
    AccountToken token = tokens.findByTokenHash(OpaqueTokens.hash(rawToken))
      .filter(found -> found.isUsable(purpose, now))
      .orElseThrow(() -> new BusinessRuleException("account.token-invalid", "This link is invalid or has expired"));
    token.use(now);
    tokens.retireAll(token.getUserId(), purpose, now);
    return token.getUserId();
  }

  @Scheduled(cron = "${wint.account.cleanup-cron:0 15 3 * * *}")
  void purgeExpired() {
    tokens.deleteExpiredBefore(clock.instant().minus(RETENTION));
  }
}
