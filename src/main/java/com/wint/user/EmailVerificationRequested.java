package com.wint.user;

import java.time.Duration;

/**
 * This account's email address must be confirmed: just registered, or a new link was asked for.
 *
 * @param language IETF tag of the language the request was made in, for the email
 */
public record EmailVerificationRequested(String email, String name, String token, String language,
  Duration validFor) {
}
