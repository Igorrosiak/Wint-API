package com.wint.mail.application;

/** A message ready to send: a plain-text body for every client and an HTML one for those that show it. */
public record Mail(String to, String subject, String text, String html) {
}
