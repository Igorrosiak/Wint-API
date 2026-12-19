# ADR-0006: Keep like and comment counters with database triggers

- Status: accepted
- Date: 2026-12-18

## Context

Every post in the feed shows how many likes and comments it has. Counting the rows for each post on every read (`count(*)` per post) is expensive on hot pages. A stored counter is cheap to read, but it must stay correct on every path that adds or removes rows, including `ON DELETE CASCADE` when a user deletes their account (their likes and comments on other people's posts disappear without any application code running).

## Decision

`posts.like_count` and `posts.comment_count` are updated by `AFTER INSERT OR DELETE` row triggers on `post_likes` and `comments`. JPA maps the counters as read-only (`insertable = false, updatable = false`), so an entity update can never overwrite them with a stale value. Likes are inserted with `ON CONFLICT DO NOTHING`, which makes them idempotent and fires the trigger only for real inserts.

## Consequences

- Counters are right for every write path, cascades included, and in the same transaction as the change (`PostIntegrationTest.deletingAnAccountUpdatesTheCountersOnOtherPeoplesPosts`).
- A little logic lives in SQL; it is small, versioned with Flyway and tested through the API.
- Each like takes a short row lock on its post. A post receiving thousands of likes per second would contend on it; the next step then is a sharded or asynchronously aggregated counter.
