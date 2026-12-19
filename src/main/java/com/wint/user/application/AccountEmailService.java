package com.wint.user.application;

import com.wint.shared.error.BusinessRuleException;
import com.wint.user.EmailVerificationRequested;
import com.wint.user.PasswordChanged;
import com.wint.user.PasswordResetRequested;
import com.wint.user.domain.AccountTokenPurpose;
import com.wint.user.domain.User;
import com.wint.user.domain.UserRepository;
import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Account flows that prove control of the email address: verifying it and resetting a forgotten
 * password. Both send a single-use link; the emails go out after commit, through the event
 * publication table, so a failed send is retried instead of lost.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class AccountEmailService {

  private final UserRepository users;
  private final AccountTokens tokens;
  private final AccountProperties properties;
  private final PasswordEncoder passwordEncoder;
  private final ApplicationEventPublisher events;
  private final Clock clock;

  /**
   * Sends a reset link if the address belongs to an account, and does nothing otherwise. The
   * caller answers the same either way, so the endpoint cannot tell who is registered.
   */
  public void requestPasswordReset(PasswordResetRequest request) {
    users.findByEmailIgnoreCase(request.email()).ifPresent(user -> {
      String token = tokens.issue(user.getId(), AccountTokenPurpose.PASSWORD_RESET, properties.passwordResetTtl());
      events.publishEvent(new PasswordResetRequested(
        user.getEmail(), user.getName(), token, language(), properties.passwordResetTtl()));
    });
  }

  /** Opening the link also proves the address is theirs, so it verifies the email too. */
  public void resetPassword(NewPasswordRequest request) {
    User user = load(tokens.redeem(request.token(), AccountTokenPurpose.PASSWORD_RESET));
    user.changePassword(passwordEncoder.encode(request.newPassword()));
    user.markEmailVerified(clock.instant());
    events.publishEvent(new PasswordChanged(user.getId()));
  }

  public void sendVerification(UUID userId) {
    User user = load(userId);
    if (user.isEmailVerified()) {
      throw new BusinessRuleException("account.already-verified", "This email address is already verified");
    }
    sendVerification(user);
  }

  void sendVerification(User user) {
    var ttl = properties.emailVerificationTtl();
    String token = tokens.issue(user.getId(), AccountTokenPurpose.EMAIL_VERIFICATION, ttl);
    events.publishEvent(new EmailVerificationRequested(user.getEmail(), user.getName(), token, language(), ttl));
  }

  public void verifyEmail(VerifyEmailRequest request) {
    load(tokens.redeem(request.token(), AccountTokenPurpose.EMAIL_VERIFICATION)).markEmailVerified(clock.instant());
  }

  private User load(UUID userId) {
    return users.findById(userId).orElseThrow(() -> new IllegalStateException("Token of a deleted user " + userId));
  }

  private static String language() {
    return LocaleContextHolder.getLocale().toLanguageTag();
  }
}
