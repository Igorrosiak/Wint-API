package com.wint.user.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.jspecify.annotations.Nullable;

/** A single-use, short-lived token sent by email. Only the SHA-256 of the raw token is stored. */
@Getter
@Entity
@Table(name = "account_tokens")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AccountToken {

  @Id
  private UUID id;

  @Column(name = "user_id", nullable = false)
  private UUID userId;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 30)
  private AccountTokenPurpose purpose;

  @Column(name = "token_hash", nullable = false, unique = true, length = 64)
  private String tokenHash;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "expires_at", nullable = false)
  private Instant expiresAt;

  @Column(name = "used_at")
  private @Nullable Instant usedAt;

  public static AccountToken issue(UUID id, UUID userId, AccountTokenPurpose purpose, String tokenHash, Instant now,
    Instant expiresAt) {
    AccountToken token = new AccountToken();
    token.id = id;
    token.userId = userId;
    token.purpose = purpose;
    token.tokenHash = tokenHash;
    token.createdAt = now;
    token.expiresAt = expiresAt;
    return token;
  }

  public boolean isUsable(AccountTokenPurpose expected, Instant now) {
    return purpose == expected && usedAt == null && now.isBefore(expiresAt);
  }

  public void use(Instant now) {
    usedAt = now;
  }
}
