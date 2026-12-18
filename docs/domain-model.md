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
```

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

## Migrations

| Version | Purpose |
|---|---|
| `V1__legacy_schema` | The schema the legacy app produced with `ddl-auto=update`. Existing databases are **baselined** at V1 and skip it |
| `V2__modernize_schema` | Converts legacy data: free-text dates (ISO and `DD/MM/YYYY`) to `date`, ordinal role to text, free-text recommendation authors to foreign keys; adds cascades, indexes, audit columns and the `refresh_tokens` table |

`LegacyDataMigrationTest` seeds rows in the legacy format and asserts the V2 conversion.
