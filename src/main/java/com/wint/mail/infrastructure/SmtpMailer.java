package com.wint.mail.infrastructure;

import com.wint.mail.application.Mail;
import com.wint.mail.application.MailProperties;
import com.wint.mail.application.Mailer;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.nio.charset.StandardCharsets;
import org.springframework.mail.MailPreparationException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

/** Sends through any SMTP server (spring.mail.*); locally, Mailpit catches everything. */
@Component
class SmtpMailer implements Mailer {

  private final JavaMailSender sender;
  private final MailProperties properties;
  private final Counter sent;

  SmtpMailer(JavaMailSender sender, MailProperties properties, MeterRegistry meters) {
    this.sender = sender;
    this.properties = properties;
    this.sent = meters.counter("wint.mails.sent");
  }

  @Override
  public void send(Mail mail) {
    MimeMessage message = sender.createMimeMessage();
    try {
      MimeMessageHelper helper = new MimeMessageHelper(message, true, StandardCharsets.UTF_8.name());
      helper.setFrom(properties.from());
      helper.setTo(mail.to());
      helper.setSubject(mail.subject());
      helper.setText(mail.text(), mail.html());
    } catch (MessagingException invalid) {
      throw new MailPreparationException("Could not build the email to " + mail.to(), invalid);
    }
    sender.send(message);
    sent.increment();
  }
}
