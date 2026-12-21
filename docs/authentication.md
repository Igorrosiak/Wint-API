# Authentication

| | Access token | Refresh token |
|---|---|---|
| Format | JWT, HS256, signed with `JWT_SECRET` (≥ 256 bits, checked at startup) | 256-bit random string, opaque |
| Lifetime | 15 minutes | 7 days |
| Claims / storage | `iss=wint-api`, `sub=<user id>`, `roles` | Only its SHA-256 hash is stored, in `refresh_tokens` |
| Client keeps it in | memory | `HttpOnly; Secure; SameSite=Strict` cookie, `Path=/api/v1/auth` |
| Verified by | Spring Security Resource Server (`JwtDecoder`) | `RefreshTokenService` |

Because the refresh token never reaches JavaScript and the access token never reaches storage, an XSS bug cannot steal a long-lived credential. Because refresh state lives in PostgreSQL, any instance can serve any request.

## Login

```mermaid
sequenceDiagram
    participant FE as Frontend
    participant API as AuthController
    participant U as UserDirectory
    participant DB as refresh_tokens
    FE->>API: POST /auth/login {email, password}
    API->>U: findCredentialsByEmail
    API->>API: passwordEncoder.matches (also runs for unknown emails)
    API->>DB: insert hash(token), new family_id
    API-->>FE: 200 {accessToken, expiresIn, user} + Set-Cookie: wint_refresh
```

Unknown emails and wrong passwords get the same `401` and take the same time, so responses don't reveal which emails are registered.

## Refresh with rotation and reuse detection

```mermaid
sequenceDiagram
    participant FE as Frontend
    participant API as AuthController
    participant DB as refresh_tokens
    FE->>API: POST /auth/refresh (cookie)
    API->>DB: select ... where token_hash = ? for update
    alt token unknown or expired
        API-->>FE: 401
    else token already revoked (reused)
        API->>DB: revoke whole family
        API-->>FE: 401 "reuse detected"
    else valid
        API->>DB: revoke it, insert successor in same family
        API-->>FE: 200 {accessToken, user} + new cookie
    end
```

A stolen refresh token can be used at most once before the legitimate client's next refresh exposes the theft and kills every token in that login's family. The row lock (`PESSIMISTIC_WRITE`) prevents two concurrent refreshes from both succeeding.

The frontend calls `/auth/refresh` on start-up, which both restores the session after a reload and returns the current user.

## CSRF protection

Browsers attach cookies by themselves, so the two requests authenticated by the refresh cookie (`POST /auth/refresh` and `POST /auth/logout`) are protected against cross-site request forgery. `SameSite=Strict` alone is not enough, because a sibling subdomain counts as "same site".

- The API uses Spring Security's **double-submit cookie**. Login and refresh issue a fresh `XSRF-TOKEN` cookie that JavaScript can read (`Path=/`, `SameSite=Strict`, same lifetime as the refresh cookie).
- The frontend echoes the cookie's value in the `X-XSRF-TOKEN` header. A forged cross-site request cannot read the cookie, so the header is missing or wrong, and the request gets a `403`.
- Bearer-token requests are not CSRF-protected because they don't need to be: browsers never attach the `Authorization` header on their own.
- `cookieAuthenticatedRequestsWithoutTheCsrfHeaderAreForbidden` and `bearerAuthenticatedRequestsNeedNoCsrfToken` pin this behavior.

## Revocation

| Event | Effect |
|---|---|
| `POST /auth/logout` | Revokes the family of the presented token, clears the cookie |
| `PUT /users/me/password` | `user` publishes `PasswordChanged`; `auth` revokes all of the user's refresh tokens |
| `POST /auth/password-reset/confirm` | Same as a password change: every session ends |
| `POST /users/me/deactivation`, a suspension | `user` publishes `AccountClosed`; `auth` revokes all of the user's refresh tokens. Writes with a leftover access token are refused at once |
| `POST /users/me/deletion` | The same; 14 days later the tokens go with the account (`ON DELETE CASCADE`) |
| Daily job | Deletes expired rows (`wint.security.refresh-token.cleanup-cron`) |

Access tokens are not revocable: they expire within 15 minutes. Until then a closed account can only read ([ADR-0016](adr/0016-account-status-and-automatic-hiding.md)). If immediate revocation is ever required, add a deny-list keyed by `jti` in Redis.

## Forgotten passwords and email verification

`POST /auth/password-reset` emails a link valid for 30 minutes and answers `202` either way, so it does not reveal who is registered. The link carries a single-use token in its URL fragment; the web app posts it to `/auth/password-reset/confirm` with the new password. New accounts get a verification link the same way and cannot post or comment until they open it. See [ADR-0010](adr/0010-account-emails.md).

## Known trade-off

Two browser tabs refreshing at the same instant race for the same token; the loser is treated as reuse and the session ends. The frontend avoids it by sharing one in-flight refresh. A server-side grace period is the next step if it shows up in practice.
