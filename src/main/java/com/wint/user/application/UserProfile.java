package com.wint.user.application;

import com.wint.user.SocialLinksView;
import java.util.UUID;

/** Public profile: what anyone can see. Never includes email, birth date or credentials. */
public record UserProfile(
  UUID id,
  String name,
  String username,
  String presentation,
  SocialLinksView links
) {
}
