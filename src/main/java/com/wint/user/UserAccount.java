package com.wint.user;

import java.time.LocalDate;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** The authenticated user's own view of their account, including private fields. */
public record UserAccount(
  UUID id,
  String name,
  String username,
  String email,
  @Nullable LocalDate birthDate,
  @Nullable String presentation,
  SocialLinksView links,
  @Nullable String avatarUrl,
  boolean emailVerified,
  /** USER or ADMIN. */
  String role
) {
}
