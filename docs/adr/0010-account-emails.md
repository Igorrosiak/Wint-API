# ADR-0010: Account emails through the outbox, with single-use links

- Status: accepted
- Date: 2026-12-19

## Context

Users could not recover a forgotten password, and nothing proved that an account's email address belonged to whoever registered it, so anyone could post under an address that is not theirs. Both problems are solved by a link sent to the address. Sending email is slow and fails in ways the user's request should not wait on or be rolled back by.

## Decision

- **A `mail` module sends email; the `user` module only asks for it.** `user` publishes `PasswordResetRequested` and `EmailVerificationRequested` in the transaction that creates the token; `mail` composes and sends the message after commit. The event publication table ([ADR-0009](0009-live-events-and-notifications.md)) makes delivery at least once: a failed send stays pending and is delivered again on restart. A user may therefore, rarely, get the same email twice.
- **Single-use tokens, stored hashed.** 256 random bits, of which `account_tokens` keeps only the SHA-256, like refresh tokens ([ADR-0002](0002-refresh-token-rotation.md)). A token is redeemed under a row lock, once. Asking for a new link retires the previous ones. Reset links last 30 minutes, verification links 48 hours.
- **The raw token appears in the pending event** until the email is sent, and then nowhere but the email. Pending events are deleted once handled, and the token's short life bounds the exposure.
- **The token travels in the URL fragment** (`/reset-password#token=…`). Browsers do not send fragments to servers nor in `Referer` headers, so it does not end up in access logs or third-party requests. The web app reads it and posts it back in a request body.
- **No account enumeration.** `POST /auth/password-reset` answers `202` whether or not the address is registered, and is rate limited per IP so it cannot be used to flood someone's inbox.
- **A reset signs the user out everywhere** (it publishes `PasswordChanged`, which revokes every refresh token) and also verifies the email address, since the link proved the user reads it.
- **Only verified accounts may post or comment.** It slows down spam with throwaway addresses. Accounts created before verification existed were marked verified by the migration.
- **Emails are written in the language of the request** that caused them (`Accept-Language`), from `messages/mail*.properties`, as plain text plus an inline-styled HTML alternative. The user's name is escaped in the HTML.
- **Any SMTP server** (`spring.mail.*`). Locally, and in the tests, Mailpit catches every message: http://localhost:8025.

## Consequences

- Production needs an SMTP provider (SES, Postmark, Resend...) and SPF/DKIM records for the sender's domain; none of it changes the code.
- There is no "change email address" flow yet. It would reuse the same tokens, sent to the new address.
- If a provider's API is preferred to SMTP, only `SmtpMailer` (the `Mailer` port's adapter) changes.
