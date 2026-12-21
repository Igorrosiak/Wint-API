package com.wint.user;

import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** What anyone may see of a member, for other modules: never the email, birth date or credentials. */
public record PublicProfile(
  UUID id, String name, String username, @Nullable String presentation, SocialLinksView links,
  @Nullable String avatarUrl
) {
}
