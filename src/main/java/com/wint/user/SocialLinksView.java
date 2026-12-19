package com.wint.user;

import org.jspecify.annotations.Nullable;

public record SocialLinksView(
  @Nullable String github,
  @Nullable String linkedin,
  @Nullable String instagram,
  @Nullable String facebook,
  @Nullable String twitter
) {
}
