# ADR-0005: Build the feed on read, paginate with keyset cursors

- Status: accepted
- Date: 2026-12-18

## Context

The feed shows the posts of the people a user follows, newest first, with infinite scroll. The two classic designs are *fan-out on read* (query the followed authors' posts when the feed is requested) and *fan-out on write* (copy each new post into every follower's precomputed timeline). Offset pagination (`LIMIT 20 OFFSET 2000`) gets slower the deeper the page, and it repeats or skips items when posts arrive while the user scrolls.

## Decision

- **Fan-out on read.** `post` asks `network`'s `FollowGraph` for the followed ids and runs one query: `author_id IN (...) AND id < :cursor ORDER BY id DESC LIMIT n + 1`, served by the index `(author_id, id DESC)`.
- **Keyset pagination over UUIDv7 ids.** UUIDv7 sorts by creation time, so the id itself is the cursor: no extra column, no ties, an index range scan at any depth. Cursors are opaque base64 tokens; one extra row tells whether a next page exists.
- Every unbounded social list uses the same `CursorRequest` / `CursorPage` primitives.

## Consequences

- No timeline storage to keep consistent: follow, unfollow, edit and delete take effect immediately.
- Feed cost grows with the number of followed accounts. Up to a few thousand followed accounts this is one indexed query.
- **When to change:** if feed latency becomes a problem, move to fan-out on write (a timeline table, or a Redis sorted set per user) for regular accounts, and keep fan-out on read for accounts with very large audiences (the hybrid model used by large networks). The cursor contract does not change.
- Clients cannot jump to page N, which an infinite-scroll UI does not need.
