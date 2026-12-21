# ADR-0015: Direct messages over WebSocket, written over REST

- Status: accepted
- Date: 2026-12-20

## Context

Members want to talk privately: a recruiter replying to a post, two developers continuing a thread. A conversation should feel live (the message appears without a refresh, "typing…", "seen"), and survive instances, reconnects and several tabs. The app already pushes notifications over Server-Sent Events ([ADR-0009](0009-live-events-and-notifications.md)), but SSE is one-way, and typing indicators are a stream from the client.

## Decision

- **A `messaging` module** owns one-to-one conversations. A pair has at most one conversation (`user_low < user_high`, unique), created by the first message with an `insert … on conflict do nothing`, so two people writing to each other at once end up in the same one.
- **Writes go over REST** (`POST /conversations`, `POST /conversations/{id}/messages`, `PUT /conversations/{id}/read`). They get validation, Problem Details, rate limiting (60 sends per 10 minutes) and idempotent reads like every other write, and they work without a socket. Only verified members can send (an unverified account would be an easy spam source), and a block in either direction stops new messages and hides the conversation from both inboxes.
- **The socket only pushes** (`/api/v1/ws`): `message`, `typing`, `read`, plus `ready` and `error`. Clients send `auth`, `typing` and `ping`. A browser cannot set an `Authorization` header on a WebSocket and a token in the URL leaks into logs, so the **first frame authenticates** with the access token, within 10 seconds. The socket closes with code `4401` when the token expires; the client reconnects with a fresh one, so a revoked session stops receiving within the token's lifetime. Only the app's origins may open it (`CORS_ALLOWED_ORIGINS`), which stops cross-site WebSocket hijacking.
- **Instances are relayed by PostgreSQL `LISTEN/NOTIFY`**, as in ADR-0009, on its own channel (`wint_messages`). Both now share `shared.pubsub.PubSub`: one listening connection for every channel, reconnecting on failure. The payload carries the recipients and the message id, never the text; the instance that holds a recipient's socket reads the message from the database. Messages stay out of the 8 kB `NOTIFY` limit and out of the database's notification queue.
- **Read receipts** are a per-member pointer (`last_read_message_id`) that only moves forward. Unread is `last_message_id > last_read_message_id`, so counting unread conversations is one indexed query, not a count over messages.
- Typing indicators are throttled on the server (one per 2 s per socket) and never stored.

## Consequences

- Live delivery is best effort, like ADR-0009: a frame sent while a listener reconnects is lost, and the client refetches the open conversation and the inbox when its socket reconnects. Messages themselves are never lost: they are written before anything is pushed.
- Each socket holds a connection-level resource on one instance. Load balancers must allow WebSocket upgrades and long idle times (the server pings every 25 s); nginx and Vite in this repository are configured for it.
- Group conversations, attachments, editing and deleting messages are out of scope; the schema (members in their own table) leaves room for groups.
- Messages are stored in clear text in PostgreSQL. End-to-end encryption would change most of this design and is not planned.
