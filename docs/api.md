# API

The OpenAPI document generated from the code is the contract: `/v3/api-docs` (JSON) and `/swagger-ui.html` when the app is running. This page is the overview.

## Conventions

- Base path `/api/v1`. Plural resource names; no trailing slashes.
- JSON in and out. Dates are ISO-8601 (`2024-03-01`, `2024-03-01T12:00:00Z`).
- Ids are UUIDv7.
- Social lists use cursor pagination: `?cursor=&limit=` (limit 1–50, default 20) returns `{ "items": [...], "nextCursor": "..." }`; send `nextCursor` back as `cursor` for the next page; it is `null` on the last page. Cursors are opaque.
- User search uses page numbers (`?page=0&size=20&sort=name`) and returns `{ "content": [...], "page": {...} }`.
- Fields that can be `null` are declared nullable in the OpenAPI document.
- Errors are [RFC 9457](https://www.rfc-editor.org/rfc/rfc9457) Problem Details. `detail` and field errors follow `Accept-Language` (English by default, Portuguese available); domain errors also carry a stable `code` (`follow.self`, `user.email-taken`...) for clients that branch on them:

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
| 413 | Upload larger than 5 MB |
| 422 | Valid request that breaks a business rule (end date before start date, following yourself) |
| 429 | Rate limit exceeded; `Retry-After` says when to retry |
| 500 | Unexpected error: logged on the server, answered without details |
| 503 | Media storage unavailable (`storage-unavailable`); safe to retry |

## Endpoints

🔓 public · 🔒 requires `Authorization: Bearer <accessToken>`

### Auth

| | Method | Path | Notes |
|---|---|---|---|
| 🔓 | POST | `/auth/login` | `{email, password}` → `{accessToken, tokenType, expiresIn, user}` + refresh cookie. Reactivates a deactivated account and cancels its scheduled deletion; `403` `account.suspended` (with `suspendedUntil`, if it ends) for a suspended one |
| 🔓 | POST | `/auth/refresh` | Reads the refresh cookie, rotates it, returns a new access token and the user |
| 🔓 | POST | `/auth/logout` | Revokes the refresh token family and clears the cookie |
| 🔓 | POST | `/auth/password-reset` | `{email}` → `202` always; emails a reset link if the address has an account |
| 🔓 | POST | `/auth/password-reset/confirm` | `{token, newPassword}` → `204`; signs out every session, verifies the email |
| 🔓 | POST | `/auth/email-verification/confirm` | `{token}` → `204` |

### Users

| | Method | Path | Notes |
|---|---|---|---|
| 🔓 | POST | `/users` | Register `{name, username, email, password, birthDate?}`; emails a verification link |
| 🔓 | GET | `/users?q=&page=&size=` | Search by name or username, in a fixed order (name); `size` is capped at 50 |
| 🔓 | GET | `/users/{username}` | Public profile (no email, birth date or credentials) |
| 🔒 | GET | `/users/me` | Own account, with `emailVerified` and `role` |
| 🔒 | POST | `/users/me/email-verification` | Sends a new verification link (`202`); `422` if already verified |
| 🔒 | PUT | `/users/me` | `{name, presentation?, links?: {github, linkedin, instagram, facebook, twitter}}` |
| 🔒 | PUT | `/users/me/password` | `{currentPassword, newPassword}`; signs out other sessions |
| 🔒 | PUT | `/users/me/avatar` | `multipart/form-data` with `file` (JPEG or PNG, ≤ 5 MB) → account with `avatarUrl` |
| 🔒 | DELETE | `/users/me/avatar` | Removes the photo |
| 🔒 | POST | `/users/me/deactivation` | `{password}` → `204`; hides the account and ends every session until its owner signs in again |
| 🔒 | POST | `/users/me/deletion` | `{password}` → `202` `{dueAt}`; hides the account now and deletes it, with everything it owns, 14 days later. Signing in before `dueAt` cancels |
| 🔓 | GET | `/media/avatars/...` | Photo bytes (`avatarUrl` points here); cached for a year |

### GitHub

| | Method | Path | Notes |
|---|---|---|---|
| 🔓 | GET | `/users/{userId}/github` | `{login, name, profileUrl, publicRepos, followers, languages[{name, repositories}], repositories[{name, description, url, language, stars, forks, pushedAt}], fetchedAt}`. 404 `github.not-linked` or `github.missing`; 503 `github.unavailable` only when nothing is cached ([ADR-0013](adr/0013-github-integration.md)) |

### Résumé and public page

| | Method | Path | Notes |
|---|---|---|---|
| 🔓 | GET | `/users/{username}/resume.pdf` | The member's résumé as a PDF download (public data only); 30 per 10 min per address |
| 🔓 | GET | `/u/{username}` *(outside `/api`)* | Server-rendered HTML page with Open Graph tags, for sharing; 404 page when unknown ([ADR-0014](adr/0014-resume-pdf-and-public-page.md)) |

### Network

| | Method | Path | Notes |
|---|---|---|---|
| 🔒 | PUT | `/users/me/following/{userId}` | Follow (idempotent) |
| 🔒 | DELETE | `/users/me/following/{userId}` | Unfollow (idempotent) |
| 🔓 | GET | `/users/{userId}/follow-stats` | `{followers, following, followedByMe}` |
| 🔓 | GET | `/users/{userId}/followers?cursor=&limit=` | Newest followers first |
| 🔓 | GET | `/users/{userId}/following?cursor=&limit=` | |
| 🔒 | GET | `/users/me/suggestions?limit=` | Who to follow: friends of friends first |

### Posts

| | Method | Path | Notes |
|---|---|---|---|
| 🔒 | GET | `/feed?cursor=&limit=` | Own posts and those of followed users, newest first |
| 🔓 | GET | `/posts?cursor=&limit=` | Explore: everyone's posts |
| 🔓 | GET | `/users/{userId}/posts?cursor=&limit=` | |
| 🔓 | GET | `/posts/{id}` | `{id, author, content, createdAt, editedAt, likeCount, commentCount, likedByMe, underReview}`; `underReview` is true only for the author, while reports keep the post hidden from everyone else |
| 🔒 | POST | `/posts` | `{content}` (≤ 3000 characters) |
| 🔒 | PUT / DELETE | `/posts/{id}` | Author only |
| 🔒 | PUT / DELETE | `/posts/{id}/like` | Idempotent; returns `{postId, likeCount, likedByMe}` |
| 🔓 | GET | `/posts/{id}/comments?cursor=&limit=` | Newest first |
| 🔒 | POST | `/posts/{id}/comments` | `{content}` (≤ 1000 characters) |
| 🔒 | DELETE | `/comments/{id}` | The comment's author or the post's author |
| 🔓 | GET | `/hashtags/{tag}/posts?cursor=&limit=` | A tag's posts, newest first; `Java`, `java` and `%23java` are the same tag |
| 🔓 | GET | `/hashtags/trending` | Up to 10 `{tag, people, posts}` used in the last 7 days, ranked by distinct people |

`@username` in a post or comment notifies that person (`MENTIONED`); `#tag` files the post under the tag. Both are read from the text on every write ([ADR-0012](adr/0012-mentions-and-hashtags.md)).

Public reads are personalized (`likedByMe`, `followedByMe`) when an access token is sent.

### Moderation

| | Method | Path | Notes |
|---|---|---|---|
| 🔒 | PUT | `/users/me/blocks/{userId}` | Blocks a user (idempotent): hides both sides from each other and ends their follows |
| 🔒 | DELETE | `/users/me/blocks/{userId}` | Unblocks |
| 🔒 | GET | `/users/me/blocks?cursor=&limit=` | The users you blocked |
| 🔒 | GET | `/users/me/blocks/{userId}` | `{blocked}`: whether you blocked them (never whether they blocked you) |
| 🔒 | POST | `/posts/{id}/report`, `/comments/{id}/report`, `/users/{userId}/report` | `{reason: SPAM\|HARASSMENT\|HATE\|MISINFORMATION\|INAPPROPRIATE\|OTHER, details?}` → `202`; once per item |
| 🛡️ | GET | `/admin/reports?cursor=&limit=` | Open reports, newest first, with `openReportsOnTarget` and the reported text |
| 🛡️ | PUT | `/admin/reports/{id}` | `{verdict: DISMISS\|REMOVE\|SUSPEND, suspensionDays?}`: resolves every open report on the item. DISMISS shows it again if it was hidden; REMOVE deletes the post or comment; SUSPEND also suspends its owner for 1–365 days, or until lifted without `suspensionDays` |
| 🛡️ | GET | `/admin/suspensions?cursor=&limit=` | Suspended accounts: `{user, since, until}` |
| 🛡️ | DELETE | `/admin/suspensions/{userId}` | Lifts a suspension |

🛡️ requires the `ADMIN` role.

A post or comment reported by 10 different people is hidden until a moderator decides. Accounts that are deactivated or suspended answer `404` everywhere, and their own writes are refused ([ADR-0016](adr/0016-account-status-and-automatic-hiding.md)).

### Notifications and live events

| | Method | Path | Notes |
|---|---|---|---|
| 🔒 | GET | `/notifications?cursor=&limit=` | Newest first: `{id, type, actor, postId, commentId, excerpt, createdAt, read}`; `type` is `POST_LIKED`, `POST_COMMENTED`, `USER_FOLLOWED` or `MENTIONED` (`commentId` set when the mention is in a comment) |
| 🔒 | GET | `/notifications/unread-count` | `{count}` |
| 🔒 | PUT | `/notifications/read` | Marks all as read |
| 🔒 | GET | `/stream` | Server-Sent Events: `ready`, `notification` (`{notification, unreadCount}`), `post` (`{postId, authorId}`, from someone you follow), `read` (`{count}`, read in another tab). Ends after 15 min: reconnect with a fresh token ([ADR-0009](adr/0009-live-events-and-notifications.md)) |

### Direct messages

Only verified members can send; a block in either direction stops new messages and hides the conversation ([ADR-0015](adr/0015-direct-messages-over-websocket.md)).

| | Method | Path | Notes |
|---|---|---|---|
| 🔒 | GET | `/conversations?cursor=&limit=` | Your inbox, latest activity first: `{id, other, lastMessage, unread, otherLastReadMessageId}` |
| 🔒 | POST | `/conversations` | `{recipientId, body}` → `201` with the message; starts the conversation or continues the existing one |
| 🔒 | GET | `/conversations/unread-count` | `{count}`: conversations with unread messages |
| 🔒 | GET | `/conversations/with/{userId}` | Your conversation with someone; `404` if none |
| 🔒 | GET | `/conversations/{id}` | One conversation (`404` unless you are in it) |
| 🔒 | GET | `/conversations/{id}/messages?cursor=&limit=` | Newest first |
| 🔒 | POST | `/conversations/{id}/messages` | `{body}` (1–2000 characters) → `201`; 60 sends per 10 min |
| 🔒 | PUT | `/conversations/{id}/read` | `{messageId}` → `204`; the other member sees it as "seen" |
|  | WS | `/ws` | WebSocket. Send `{"type":"auth","token":"<access token>"}` first (10 s); then receive `ready`, `message` (`{message}`), `typing` (`{conversationId, userId}`), `read` (`{conversationId, userId, messageId}`), `error` (`{code}`). Send `typing` (`{conversationId}`) and `ping`. Closed with `4401` when the token expires |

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
