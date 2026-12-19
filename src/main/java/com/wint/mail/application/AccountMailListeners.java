package com.wint.mail.application;

import com.wint.user.EmailVerificationRequested;
import com.wint.user.PasswordResetRequested;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

/**
 * Sends account emails once the transaction that asked for them commits. If sending fails the
 * event stays in the publication table and is delivered again on restart (ADR-0010).
 */
@Component
@RequiredArgsConstructor
class AccountMailListeners {

  private final AccountMails mails;
  private final Mailer mailer;

  @ApplicationModuleListener
  void on(PasswordResetRequested event) {
    var content = new AccountMails.Content("password-reset", event.email(), event.name(), "/reset-password",
      event.token(), event.validFor().toMinutes());
    mailer.send(mails.compose(content, Locale.forLanguageTag(event.language())));
  }

  @ApplicationModuleListener
  void on(EmailVerificationRequested event) {
    var content = new AccountMails.Content("email-verification", event.email(), event.name(), "/verify-email",
      event.token(), event.validFor().toHours());
    mailer.send(mails.compose(content, Locale.forLanguageTag(event.language())));
  }
}
