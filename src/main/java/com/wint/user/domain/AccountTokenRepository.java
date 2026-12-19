package com.wint.user.domain;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AccountTokenRepository extends JpaRepository<AccountToken, UUID> {

  /** Locked, so two requests racing with the same link cannot both use it. */
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  Optional<AccountToken> findByTokenHash(String tokenHash);

  /** Retires every unused token of the purpose: only the newest link sent ever works. */
  @Modifying
  @Query("""
    update AccountToken t set t.usedAt = :now
    where t.userId = :userId and t.purpose = :purpose and t.usedAt is null""")
  int retireAll(@Param("userId") UUID userId, @Param("purpose") AccountTokenPurpose purpose,
    @Param("now") Instant now);

  @Modifying
  @Query("delete from AccountToken t where t.expiresAt < :threshold")
  int deleteExpiredBefore(@Param("threshold") Instant threshold);
}
