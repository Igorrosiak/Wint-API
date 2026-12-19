package com.wint.mail.application;

import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;

/**
 * Writes the account emails in the language of the request that caused them. The token travels
 * in the URL fragment: browsers never send it to a server, nor leak it in a Referer header.
 */
@Component
@RequiredArgsConstructor
class AccountMails {

  private final MessageSource messages;
  private final MailProperties properties;

  /** The parts of one message, looked up under {@code mail.<template>.*}. */
  record Content(String template, String to, String name, String path, String token, Object expiry) {
  }

  Mail compose(Content content, Locale locale) {
    String link = properties.appUrl() + content.path() + "#token=" + content.token();
    String prefix = "mail." + content.template() + ".";
    String greeting = text("mail.greeting", locale, content.name());
    String intro = text(prefix + "intro", locale);
    String action = text(prefix + "action", locale);
    String expiry = text(prefix + "expiry", locale, content.expiry());
    String ignore = text(prefix + "ignore", locale);
    String signature = text("mail.signature", locale);
    String plain = String.join("\n\n", greeting, intro, action + ": " + link, expiry, ignore, signature);
    String html = MailLayout.render(greeting, intro, action, link, expiry + " " + ignore, signature);
    return new Mail(content.to(), text(prefix + "subject", locale), plain, html);
  }

  private String text(String code, Locale locale, Object... args) {
    return messages.getMessage(code, args, locale);
  }
}
