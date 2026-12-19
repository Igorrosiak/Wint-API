package com.wint.mail.application;

/** Sends a message or throws, so the event that asked for it stays pending and is retried. */
public interface Mailer {

  void send(Mail mail);
}
