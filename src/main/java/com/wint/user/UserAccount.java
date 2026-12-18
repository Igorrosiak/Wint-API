package com.wint.user;

import java.time.LocalDate;
import java.util.UUID;

/** The authenticated user's own view of their account, including private fields. */
public record UserAccount(
  UUID id,
  String name,
  String username,
  String email,
  LocalDate birthDate,
  String presentation,
  SocialLinksView links
) {
}
