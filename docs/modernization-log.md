# Modernization log

In December 2026 the legacy code (tag [`legacy-baseline`](https://github.com/Igorrosiak/Wint-API/tree/legacy-baseline)) was reviewed and every problem found was given an ID. This page tracks each one to its resolution. Frontend items live in the [Wint-Frontend log](https://github.com/Igorrosiak/Wint-Frontend/blob/main/docs/modernization-log.md).

How the work was done:

1. **Make it build** without touching behavior (Spring Boot 3.1 → 4.2, Java 17 → 25).
2. **Characterize** the critical bugs with integration tests that passed on the legacy code, proving each bug existed.
3. **Restructure** into modules and fix, inverting those tests so they now prove the fix.
4. **Lock it in** with architecture rules that fail the build.

Status: ✅ resolved · 🟡 partially resolved · ⏳ planned

## Security

| ID | Legacy issue | Status | Resolution |
|---|---|---|---|
| SEC-01 | Entities serialized as JSON exposed BCrypt hashes | ✅ | Response records only; rule R4; `loginNeverExposesThePasswordHash`, `publicProfileHidesPrivateFields` |
| SEC-02 | Any user could update or delete any resource | ✅ | Ownership checks in every service; `otherUsersCannotChangeTheResource` |
| SEC-03 | `PUT /user/{id}` stored the password in plain text | ✅ | Dedicated `PUT /users/me/password` that requires the current password and hashes the new one |
| SEC-04 | Clients chose their own role at registration | ✅ | Role is always `USER` server-side; the field is ignored |
| SEC-05 | Refresh endpoint accepted access tokens | ✅ | Refresh tokens are opaque and looked up by hash; `refreshRejectsAnAccessToken` |
| SEC-06 | Refresh token sent in the URL | ✅ | `HttpOnly` cookie scoped to `/api/v1/auth` |
| SEC-07 | Insecure defaults for the JWT secret and DB password | ✅ | No defaults outside the `local` profile; the secret is validated at startup (≥ 256 bits) |
| SEC-09 | No rate limiting on login/registration | ✅ | Token buckets per endpoint (login, registration, refresh, publishing, uploads) shared by every instance through PostgreSQL; 429 with `Retry-After`; `RateLimitIntegrationTest` |
| SEC-10 | No rotation, revocation or logout | ✅ | Rotation with reuse detection, logout, revocation on password change; see [authentication](authentication.md) |
| SEC-11 | *Found in the modernization PR by CodeQL:* CSRF protection was disabled, yet refresh and logout are authenticated by a cookie | ✅ | Double-submit CSRF token scoped to the cookie-authenticated endpoints; bearer requests unaffected; `cookieAuthenticatedRequestsWithoutTheCsrfHeaderAreForbidden` |
| — | User enumeration through login timing | ✅ | Unknown emails still run a password check; same message for both cases |

## Correctness

| ID | Legacy issue | Status | Resolution |
|---|---|---|---|
| BUG-01 | Did not compile on JDK 23+ | ✅ | Boot 4.2, Lombok in `annotationProcessorPaths` |
| BUG-02 | `BeanUtils.copyProperties(record, entity)` | ✅ | Removed; entities change through explicit domain methods |
| BUG-03 | Owner id in DTOs never resolved → saves failed | ✅ | Owner taken from the access token (`@CurrentUserId`) |
| BUG-04 | Infinite JSON recursion `User ↔ Blog` | ✅ | No bidirectional relations; responses are flat records |
| BUG-05 | `Work` serialized as `{}` | ✅ | Explicit `WorkResponse` |
| BUG-06 | Invalid or expired token → 500 | ✅ | Spring Security Resource Server returns 401; `invalidBearerTokenIsUnauthorizedNotServerError` |
| BUG-07 | Null check after use in refresh | ✅ | Flow rewritten |
| BUG-10 | Login response had no user `id` | ✅ | `UserAccount` includes `id` |
| BUG-11 | Frontend called endpoints that did not exist | ✅ | API redesigned as `/api/v1`; the frontend now generates its client from the OpenAPI contract, which `OpenApiContractTest` guards. Posts/follow return as new features |
| BUG-12 | Token expiry used a hard-coded `-03:00` offset | ✅ | `Clock`-based `Instant`s in UTC |
| BUG-13 | `catch (Exception)` returned empty 400/500 | ✅ | `GlobalExceptionHandler` with Problem Details; rule R7 |

## Design and scalability

| ID | Legacy issue | Status | Resolution |
|---|---|---|---|
| ARCH-01 | Services returned `ResponseEntity` | ✅ | Rule R3 |
| ARCH-02 | Entities used as API contracts | ✅ | Request/response records; rule R4 |
| ARCH-03 | In-memory token store blocked horizontal scaling | ✅ | Refresh tokens in PostgreSQL; the API is stateless |
| ARCH-04 | `ddl-auto=update`, no migrations | ✅ | Flyway with legacy baseline (V1) and data migration (V2) |
| ARCH-05 | No pagination | ✅ | Keyset cursors for every unbounded social list (feed, posts, comments, followers); page numbers for user search |
| ARCH-06 | Dates as free text | ✅ | `date` / `timestamptz` columns; legacy formats migrated |
| ARCH-07 | Recommendation author as free text | ✅ | `author_id` foreign key |
| ARCH-08 | Field injection | ✅ | Constructor injection; rule R6 |
| ARCH-09 | CORS configured twice, hard-coded | ✅ | Single configuration from `CORS_ALLOWED_ORIGINS` |
| ARCH-10 | Capitalized, misspelled packages (`Entitys`) | ✅ | `com.wint.<module>.{web,application,domain}` |
| ARCH-12 | Almost no tests, no CI | ✅ | 138 integration, unit and architecture tests, ~95% line coverage, GitHub Actions + CodeQL + Dependabot |
