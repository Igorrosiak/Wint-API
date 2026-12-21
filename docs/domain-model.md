# Domain model

Schema is owned by Flyway (`src/main/resources/db/migration`). Hibernate only validates it.

```mermaid
erDiagram
    USERS ||--o{ SKILLS : owns
    USERS ||--o{ CURRICULUMS : owns
    USERS ||--o{ WORKS : owns
    USERS ||--o{ BLOGS : writes
    USERS ||--o{ RECOMMENDATIONS : "receives (recipient_id)"
    USERS ||--o{ RECOMMENDATIONS : "writes (author_id)"
    USERS ||--o{ REFRESH_TOKENS : has
    USERS ||--o{ ACCOUNT_TOKENS : has
    USERS ||--o{ BLOCKS : "blocks (blocker_id)"
    USERS ||--o{ REPORTS : "files (reporter_id)"
    USERS ||--o{ FOLLOWS : "follows (follower_id)"
    USERS ||--o{ FOLLOWS : "is followed (followee_id)"
    USERS ||--o{ POSTS : writes
    POSTS ||--o{ POST_LIKES : receives
    POSTS ||--o{ POST_HASHTAGS : "is tagged"
    USERS ||--o{ POST_LIKES : gives
    POSTS ||--o{ COMMENTS : has
    USERS ||--o{ COMMENTS : writes
    USERS ||--o{ NOTIFICATIONS : "receives (recipient_id)"
    USERS ||--o{ NOTIFICATIONS : "causes (actor_id)"
    POSTS |o--o{ NOTIFICATIONS : about

    USERS {
        uuid id PK
        varchar name
        varchar username "unique, case-insensitive"
        varchar email "unique, stored lowercase"
        varchar password "delegating encoder, {bcrypt}"
        date birth_date "optional"
        varchar role "USER"
        varchar presentation
        varchar github_link
        varchar linkedin_link
        varchar instagram_link
        varchar facebook_link
        varchar twitter_link
        varchar avatar_key "object-storage key, optional"
        timestamptz email_verified_at "null until the address is confirmed"
        timestamptz deactivated_at "set by the owner"
        timestamptz deletion_due_at "null unless deletion was asked for"
        timestamptz suspended_at "set by a moderator"
        timestamptz suspended_until "null = until lifted"
    }
    SKILLS {
        uuid id PK
        uuid user_id FK
        varchar name
        varchar description
        varchar icon
    }
    CURRICULUMS {
        uuid id PK
        uuid user_id FK
        varchar name
        varchar tag
        varchar image "URL"
    }
    WORKS {
        uuid id PK
        uuid user_id FK
        varchar role
        varchar localization
        date start_date
        date end_date "null = current position"
        varchar_array tags
        varchar_array occupations
    }
    BLOGS {
        uuid id PK
        uuid user_id FK
        varchar title
        varchar description
        text content
        varchar image "URL, optional"
        timestamptz published_at
    }
    RECOMMENDATIONS {
        uuid id PK
        uuid recipient_id FK
        uuid author_id FK
        varchar description
        varchar relationship
    }
    REFRESH_TOKENS {
        uuid id PK
        uuid user_id FK
        uuid family_id
        varchar token_hash "SHA-256, unique"
        timestamptz expires_at
        timestamptz revoked_at
    }
    FOLLOWS {
        uuid id PK "UUIDv7, the list cursor"
        uuid follower_id FK
        uuid followee_id FK
    }
    POSTS {
        uuid id PK "UUIDv7, the feed cursor"
        uuid author_id FK
        varchar content "up to 3000 characters"
        timestamptz edited_at "optional"
        int like_count "kept by trigger"
        int comment_count "kept by trigger"
    }
    POST_LIKES {
        uuid post_id PK
        uuid user_id PK
    }
    POST_HASHTAGS {
        uuid post_id PK
        varchar tag PK
        timestamptz created_at
    }
    COMMENTS {
        uuid id PK
        uuid post_id FK
        uuid author_id FK
        varchar content "up to 1000 characters"
    }
    NOTIFICATIONS {
        uuid id PK
        uuid recipient_id FK
        uuid actor_id FK
        varchar type "POST_LIKED, POST_COMMENTED, USER_FOLLOWED"
        uuid post_id FK "optional"
        uuid comment_id FK "optional"
        varchar excerpt "snapshot, up to 100 characters"
        timestamptz read_at "optional"
    }
```

`rate_limit_buckets` (Bucket4j state, keyed by rule and client) and `event_publication` (Spring Modulith's outbox of pending domain events) are infrastructure and have no relationships.

Every business table also has `created_at`, `updated_at` and `version` (optimistic locking). Every foreign key to `users` is `ON DELETE CASCADE`, so deleting an account removes everything it owns.

## Invariants

| Rule | Enforced in |
|---|---|
| Email and username are unique regardless of case | service check + unique indexes on `lower(...)` |
| Only the owner changes or deletes a skill, portfolio item, work or blog | `Ownership.require` in each service |
| A work's end date is not before its start date | `WorkDetails.hasValidPeriod()` → 422 |
| Users cannot recommend themselves | service → 422, plus `ck_recommendations_not_self` |
| One recommendation per author → recipient pair | service → 409, plus `uq_recommendations_author_recipient` |
| Only the author edits a recommendation; author or recipient deletes it | `RecommendationService` |
| A refresh token is used once; reuse revokes its family | `RefreshTokenService.rotate` |
| An emailed link works once, before it expires, and only the newest of its kind | `AccountTokens.redeem` (row lock) |
| Blocks hide both users from each other; no follow, like, comment or notification crosses them | `BlockList` in `PostService`, `CommentService`, `NetworkService`, `NotificationService` |
| A user reports an item once; nobody reports their own content | `uq_reports_once`, `ReportService` → 422 |
| Only users with a verified email post or comment | `Authors.requireVerified` → 403 `account.email-unverified` |
| Users cannot follow themselves; a pair is followed once | service → 422, plus `ck_follows_not_self` and `uq_follows_pair` |
| A post's tags always match its text (lowercase, NFC, at most 10) | `Post` rewrites `post_hashtags` from the content on publish and edit (`PostText`) |
| A mention notifies each person once per post or comment, never the author | `Mentions` drops the author; `notifications_once` absorbs repeats from edits |
| A user likes a post at most once | `post_likes` primary key; `ON CONFLICT DO NOTHING` makes likes idempotent |
| Like and comment counters match their rows, cascades included | triggers `trg_post_likes_count`, `trg_comments_count` ([ADR-0006](adr/0006-counters-maintained-by-triggers.md)) |
| Only the author edits or deletes a post; a comment is deleted by its author or the post's author | `PostService`, `CommentService` |
| One notification per recipient, actor, type, post and comment; none for your own actions | `notifications_once` (`UNIQUE NULLS NOT DISTINCT`), `NotificationService` |

## Migrations

| Version | Purpose |
|---|---|
| `V1__legacy_schema` | The schema the legacy app produced with `ddl-auto=update`. Existing databases are **baselined** at V1 and skip it |
| `V2__modernize_schema` | Converts legacy data: free-text dates (ISO and `DD/MM/YYYY`) to `date`, ordinal role to text, free-text recommendation authors to foreign keys; adds cascades, indexes, audit columns and the `refresh_tokens` table |
| `V3__rate_limit_buckets` | Token-bucket state for rate limiting |
| `V4__follows` | The follow graph |
| `V5__posts` | Posts, likes, comments and their counter triggers |
| `V6__user_avatars` | Profile photo key |
| `V7__notifications` | Notifications and the domain event outbox |
| `V8__account_emails` | `users.email_verified_at` (existing accounts count as verified) and single-use `account_tokens` |
| `V9__moderation` | `blocks` and `reports` (with the moderation queue index) |
| `V10__mentions_and_hashtags` | `MENTIONED` notifications and `post_hashtags`, backfilled from existing posts |
| `V11__github_profiles` | Cache of each member's GitHub overview |
| `V12__direct_messages` | `conversations` (one per pair), `conversation_members` (read pointers) and `messages` |
| `V13__account_status` | `users.deactivated_at`, `suspended_at`, `suspended_until`; `hidden_at` on posts and comments |
| `V14__scheduled_account_deletion` | `users.deletion_due_at` |
| `V15__user_search_indexes` | Trigram indexes for people search |
| `db/seed/R__local_demo_*` | Demo data, loaded **only** by the `local` profile |

`LegacyDataMigrationTest` seeds rows in the legacy format and asserts the V2 conversion.
