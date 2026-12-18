# ADR-0002: Short-lived JWT access tokens and rotating opaque refresh tokens

- Status: accepted
- Date: 2026-12-18

## Context

The legacy flow issued two JWTs signed with the same key, sent the refresh token in the URL, accepted access tokens as refresh tokens, and cached tokens in an in-memory map. The frontend kept the refresh token in `localStorage`.

## Decision

- **Access token**: 15-minute HS256 JWT, verified by Spring Security's Resource Server. No custom security filter.
- **Refresh token**: 256-bit random opaque value, delivered in an `HttpOnly; Secure; SameSite=Strict` cookie scoped to `/api/v1/auth`. Only its SHA-256 hash is stored, in PostgreSQL.
- **Rotation**: every refresh revokes the presented token and issues a successor in the same family.
- **Reuse detection**: presenting a revoked token revokes the whole family.
- **Revocation** on logout and password change (via the `PasswordChanged` event).
- **CSRF**: the cookie-authenticated endpoints (refresh, logout) require a double-submit token; see [authentication](../authentication.md#csrf-protection).

## Alternatives considered

- *Stateless JWT refresh tokens*: cannot be revoked, which was the original problem.
- *Redis token store*: faster, but adds infrastructure the project doesn't need yet. The repository interface keeps that swap local to the `auth` module.
- *External identity provider (Keycloak, Auth0)*: right for SSO and enterprise needs, too heavy for the current scope. Moving to it later only replaces the `auth` module, since the rest of the app depends only on a standard JWT.

## Consequences

- The API is stateless across instances.
- One extra indexed lookup per refresh (every 15 minutes per active user).
- Concurrent refreshes from two tabs can trip reuse detection; the frontend serializes refreshes.
