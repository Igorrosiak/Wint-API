package com.wint.mail.application;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * @param from   sender, e.g. {@code Wint <no-reply@wint.dev>}
 * @param appUrl base URL of the web app the links in emails open
 */
@ConfigurationProperties(prefix = "wint.mail")
public record MailProperties(String from, String appUrl) {
}
