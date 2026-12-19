package com.wint.user;

import java.time.Duration;

/**
 * Someone asked to reset the password of this account. The raw token only lives in this event
 * (kept in the event publication table until the email is sent) and in the email itself.
 *
 * @param language IETF tag of the language the request was made in, for the email
 */
public record PasswordResetRequested(String email, String name, String token, String language, Duration validFor) {
}
