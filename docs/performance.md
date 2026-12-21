# Performance and load tests

Load scripts live in [`load/`](../load) and run with [k6](https://grafana.com/docs/k6/) from its Docker image, against the API running locally with the demo seed. They sign the seeded fictional members in once and then measure the API, not password hashing.

| Script | Traffic | Thresholds (fail the run) |
|---|---|---|
| `read-mix.js` | Ramping virtual users (default 50) browsing: feed, explore, trending, a profile and its posts, both unread badges, the message inbox; 1–3 s think time | p95 < 300 ms per endpoint, errors < 1% |
| `write-mix.js` | A constant 20 writes/s: 60% like (then unlike), 30% comment, 10% post; everything created is deleted again | p95 < 300 ms, errors < 1%, no dropped iterations |
| `messages.js` | 20 members, each holding a WebSocket and sending a message every 2 s; times each message from the send to its arrival on the sender's own socket (write, `NOTIFY`, listener, push) | delivery p95 < 300 ms, none lost |

## Running

```bash
# The API with the demo seed, rate limiting off (every virtual user shares one address)
WINT_RATELIMIT_ENABLED=false ./mvnw spring-boot:run -Dspring-boot.run.profiles=local

# Any script; on Linux use --network host and BASE_URL=http://localhost:8080
docker run --rm -v "$PWD/load:/load" -e BASE_URL=http://host.docker.internal:8080 \
  grafana/k6:2.4.0 run /load/read-mix.js
```

Knobs, as environment variables: `VUS`, `RAMP`, `HOLD` (read mix), `RATE`, `DURATION` (write mix), `VUS`, `HOLD_MS` (messages), and `P95_MS` for every threshold. The scripts only know the local seed's fictional members and password: never point them at a database with real people in it. `messages.js` leaves its messages in conversations between seeded members (never the demo account); `docker compose down -v` resets the local database.

## Baseline (2026-12-20)

One machine: the API on the JVM (Java 25, default settings, 20 logical CPUs), PostgreSQL 17 in Docker Desktop on Windows, k6 in Docker. Local numbers have no network latency and the demo data is small (12 members, ~40 posts), so they show the per-request overhead of the stack, not how the queries grow with data.

| Scenario | Throughput | p95 | Errors |
|---|---|---|---|
| Read mix, 50 VUs | 127 req/s | feed 10.3 ms · explore 7.9 · profile 5.3 · profile posts 7.5 · badges 5.1 · inbox 6.5 · trending 4.0 | 0 of 12,963 |
| Read mix, 200 VUs | 479 req/s | feed 9.5 ms · explore 7.9 · profile 4.5 · profile posts 7.3 · badges 4.6 · inbox 8.5 · trending 4.1 | 0 of 42,163 |
| Write mix, 20/s | 40 req/s | like 11.3 ms · comment 13.3 · post 13.7 | 0 of 2,414 |
| Messages, 20 sockets | 10 sends/s | send 34.6 ms · **delivery 51 ms** (median 40) · socket connect 29 | 0 lost of 591 |

## What the load tests found

The first write-mix run logged 11 `DataIntegrityViolationException`s from the notification listener. A comment deleted right after it was posted could disappear between the notification's existence check and its insert; the insert then failed on the foreign key, and the `PostCommented` event stayed in the outbox, failing again on every restart. The check now locks the post and comment it reads (`for key share`, the lock the foreign key takes anyway), so the insert waits for a delete in flight and then skips the notification. `NotificationTargetRaceTest` reproduces the race deterministically with two connections. After the fix the run logs no errors, and the stuck events completed when the API restarted.

## Next steps

- Measure with realistic volume (hundreds of thousands of posts and follows) to see the feed and trending queries grow: a bulk data generator for a throwaway database.
- Run the scripts in CI on demand (a `workflow_dispatch` job with the API and PostgreSQL as services) and keep the summaries as artifacts to compare releases.
- Several API instances behind a proxy, to measure the `LISTEN/NOTIFY` relay between them.
