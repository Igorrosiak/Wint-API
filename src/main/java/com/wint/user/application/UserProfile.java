package com.wint.user.application;

import com.wint.user.SocialLinksView;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Public profile: what anyone can see. Never includes email, birth date or credentials. */
public record UserProfile(
  UUID id,
  String name,
  String username,
  @Nullable String presentation,
  SocialLinksView links,
  @Nullable String avatarUrl
) {
}
