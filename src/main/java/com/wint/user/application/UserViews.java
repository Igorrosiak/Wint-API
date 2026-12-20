package com.wint.user.application;

import com.wint.user.SocialLinksView;
import com.wint.user.UserAccount;
import com.wint.user.UserSummary;
import com.wint.user.domain.SocialLinks;
import com.wint.user.domain.User;
import org.jspecify.annotations.Nullable;

final class UserViews {

  private UserViews() {
  }

  static UserAccount account(User user) {
    return new UserAccount(
      user.getId(), user.getName(), user.getUsername(), user.getEmail(),
      user.getBirthDate(), user.getPresentation(), links(user.getLinks()), avatarUrl(user),
      user.isEmailVerified(), user.getRole().name()
    );
  }

  static UserProfile profile(User user) {
    return new UserProfile(
      user.getId(), user.getName(), user.getUsername(), user.getPresentation(), links(user.getLinks()),
      avatarUrl(user)
    );
  }

  static UserSummary summary(User user) {
    return new UserSummary(user.getId(), user.getName(), user.getUsername(), avatarUrl(user));
  }

  static SocialLinks toDomain(SocialLinksView view) {
    if (view == null) {
      return SocialLinks.empty();
    }
    return new SocialLinks(view.github(), view.linkedin(), view.instagram(), view.facebook(), view.twitter());
  }

  /** Served by MediaController; relative, so it works behind any host or proxy. */
  private static @Nullable String avatarUrl(User user) {
    return user.getAvatarKey() == null ? null : "/api/v1/media/" + user.getAvatarKey();
  }

  private static SocialLinksView links(SocialLinks links) {
    return new SocialLinksView(
      links.github(), links.linkedin(), links.instagram(), links.facebook(), links.twitter()
    );
  }
}
