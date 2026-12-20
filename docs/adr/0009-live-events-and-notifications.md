# ADR-0009: Notifications and live events over SSE, relayed by PostgreSQL

- Status: accepted
- Date: 2026-12-18

## Context

Users should learn about likes, comments and new followers without reloading, and see that people they follow posted something new. The API runs as several stateless instances behind a load balancer ([ADR-0007](0007-rate-limiting-in-postgresql.md)), so a user's connection and the event that concerns them are usually on different instances.

## Decision

- **Server-Sent Events** (`GET /api/v1/stream`) instead of WebSockets: the traffic is server → client only, SSE is plain HTTP (proxies, HTTP/2, the existing auth and rate limiting all apply) and reconnection is part of the protocol. The browser reads the stream with `fetch`, so the access token travels in the `Authorization` header and never in a URL.
- A stream ends after 15 minutes, the access token's lifetime; the client reconnects with a fresh token, so a revoked session stops receiving within one token lifetime. A heartbeat every 25 s keeps idle proxies from cutting it. At most 5 streams per user (tabs); the oldest is closed.
- **Domain events, delivered through a transactional outbox.** `post` and `network` publish `PostLiked`, `PostCommented`, `PostPublished` and `UserFollowed` in the transaction that changes the data. Spring Modulith stores them in `event_publication`; the `notification` module handles them after commit in its own transaction, and the publication is deleted once handled. Events still pending after a crash are delivered again on restart. Notifications are unique per (recipient, actor, type, post, comment), so a redelivery or a like → unlike → like does not notify twice.
- **Instances are relayed by PostgreSQL `LISTEN/NOTIFY`**, again no new infrastructure. Every instance listens on one channel and delivers to its own connections. `NOTIFY` is transactional, so nothing is announced before it commits. Followers of a new post's author are resolved on the receiving instance among *its* connected users: the cost is bounded by connections, not by follower count.
- **New posts are announced, not inserted**: the feed shows "N novos posts", the reader decides when to jump. New posts are not stored as notifications.

## Consequences

- Delivery is at least once for stored notifications and best effort for live events: a message sent while an instance's listener is reconnecting is lost, and the client refetches when its stream reconnects.
- `NOTIFY` payloads are capped at 8000 bytes; live payloads are small (a notification view is under 1 kB) and carry no post bodies.
- Each instance holds one extra database connection for listening.
- Past a few thousand live messages per second, or when the database should stop carrying this traffic, move the broadcast to Redis pub/sub or a message broker: only `shared.pubsub.PubSub` changes (it also carries direct messages since [ADR-0015](0015-direct-messages-over-websocket.md)).
