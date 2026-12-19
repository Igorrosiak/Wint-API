package com.wint.post.application;

import com.wint.shared.error.ForbiddenException;
import com.wint.user.UserDirectory;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Who may write in public: only accounts whose email address is confirmed, to slow down spam. */
@Component
@RequiredArgsConstructor
class Authors {

  private final UserDirectory users;

  void requireVerified(UUID userId) {
    if (!users.isEmailVerified(userId)) {
      throw new ForbiddenException("account.email-unverified", "Confirm your email address before posting");
    }
  }
}
