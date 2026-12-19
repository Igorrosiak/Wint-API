package com.wint.user.web;

import com.wint.shared.security.CurrentUserId;
import com.wint.user.application.AccountEmailService;
import com.wint.user.application.NewPasswordRequest;
import com.wint.user.application.PasswordResetRequest;
import com.wint.user.application.VerifyEmailRequest;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Password reset and email verification: the flows that work through a link sent by email. */
@RestController
@RequiredArgsConstructor
class AccountEmailController {

  private final AccountEmailService accountEmails;

  /** Always 202, whether or not the address has an account, so it cannot be used to find users. */
  @PostMapping("/api/v1/auth/password-reset")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void requestPasswordReset(@RequestBody @Valid PasswordResetRequest request) {
    accountEmails.requestPasswordReset(request);
  }

  /** Signs the user out everywhere: every refresh token they had is revoked. */
  @PostMapping("/api/v1/auth/password-reset/confirm")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void resetPassword(@RequestBody @Valid NewPasswordRequest request) {
    accountEmails.resetPassword(request);
  }

  /** Public: the link may be opened on a device where the user is not signed in. */
  @PostMapping("/api/v1/auth/email-verification/confirm")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  void verifyEmail(@RequestBody @Valid VerifyEmailRequest request) {
    accountEmails.verifyEmail(request);
  }

  @PostMapping("/api/v1/users/me/email-verification")
  @ResponseStatus(HttpStatus.ACCEPTED)
  void resendVerification(@CurrentUserId UUID userId) {
    accountEmails.sendVerification(userId);
  }
}
