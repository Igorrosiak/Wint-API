# API

The OpenAPI document generated from the code is the contract: `/v3/api-docs` (JSON) and `/swagger-ui.html` when the app is running. This page is the overview.

## Conventions

- Base path `/api/v1`. Plural resource names; no trailing slashes.
- JSON in and out. Dates are ISO-8601 (`2024-03-01`, `2024-03-01T12:00:00Z`).
- Ids are UUIDv7.
- Lists that can grow without bound are paginated (`?page=0&size=20&sort=name`) and return `{ "content": [...], "page": { "size", "number", "totalElements", "totalPages" } }`.
- Errors are [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) Problem Details:

```json
{
  "type": "https://wint.dev/problems/validation",
  "title": "Bad Request",
  "status": 400,
  "detail": "The request has invalid fields",
  "errors": { "email": "must be a well-formed email address" }
}
```

| Status | Meaning |
|---|---|
| 400 | Malformed body or invalid fields (`errors` lists them) |
| 401 | Missing, invalid or expired credentials |
| 403 | Authenticated, but not allowed to change this resource |
| 404 | Resource does not exist |
| 409 | Conflicts with existing data (duplicate email, second recommendation) |
| 422 | Valid request that breaks a business rule (end date before start date) |

## Endpoints

🔓 public · 🔒 requires `Authorization: Bearer <accessToken>`

### Auth

| | Method | Path | Notes |
|---|---|---|---|
| 🔓 | POST | `/auth/login` | `{email, password}` → `{accessToken, tokenType, expiresIn, user}` + refresh cookie |
| 🔓 | POST | `/auth/refresh` | Reads the refresh cookie, rotates it, returns a new access token and the user |
| 🔓 | POST | `/auth/logout` | Revokes the refresh token family and clears the cookie |

### Users

| | Method | Path | Notes |
|---|---|---|---|
| 🔓 | POST | `/users` | Register `{name, username, email, password, birthDate?}` |
| 🔓 | GET | `/users?q=&page=&size=` | Search by name or username |
| 🔓 | GET | `/users/{username}` | Public profile (no email, birth date or credentials) |
| 🔒 | GET | `/users/me` | Own account |
| 🔒 | PUT | `/users/me` | `{name, presentation?, links?: {github, linkedin, instagram, facebook, twitter}}` |
| 🔒 | PUT | `/users/me/password` | `{currentPassword, newPassword}`; signs out other sessions |
| 🔒 | DELETE | `/users/me` | Deletes the account and everything it owns |

### Profile sections

`skills`, `curriculums`, `works` and `blogs` follow one pattern:

| | Method | Path |
|---|---|---|
| 🔓 | GET | `/users/{userId}/{resource}` |
| 🔒 | POST | `/{resource}` (owner is the caller) |
| 🔒 | PUT | `/{resource}/{id}` (owner only) |
| 🔒 | DELETE | `/{resource}/{id}` (owner only) |

Blogs also have 🔓 `GET /blogs/{id}`. The per-user blog list returns summaries without `content`.

| Resource | Body |
|---|---|
| skills | `{name, description, icon}` |
| curriculums | `{name, tag, image}` |
| works | `{role, localization, startDate, endDate?, tags[], occupations[]}` |
| blogs | `{title, description, content, image?}` |

### Recommendations

| | Method | Path | Notes |
|---|---|---|---|
| 🔓 | GET | `/users/{userId}/recommendations` | Includes `author: {id, name, username}` |
| 🔒 | POST | `/users/{userId}/recommendations` | `{description, relationship}`; not to yourself, once per recipient |
| 🔒 | PUT | `/recommendations/{id}` | Author only |
| 🔒 | DELETE | `/recommendations/{id}` | Author or recipient |
