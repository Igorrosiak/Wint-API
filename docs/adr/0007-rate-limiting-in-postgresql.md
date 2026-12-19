# ADR-0007: Rate limit with token buckets stored in PostgreSQL

- Status: accepted
- Date: 2026-12-18

## Context

Login, registration, refresh and publishing needed limits (SEC-09). The API runs as several stateless instances, so per-instance in-memory limits would multiply the effective limit by the number of instances.

## Decision

- Bucket4j token buckets, one per rule and client, with their state in a PostgreSQL table (`rate_limit_buckets`, `SELECT ... FOR UPDATE`). Every instance enforces the same limit, and no new infrastructure is needed.
- Rules live in configuration (`wint.rate-limit.rules`): method, path pattern, capacity, period, and key (client IP, or the signed-in user for writes).
- The filter runs inside the security chain after authentication, so per-user keys are available. Rejections are `429` Problem Details with `Retry-After`.
- Client IPs come from `X-Forwarded-For` only when the request arrives from a private-network proxy (Tomcat `RemoteIpValve`), so clients cannot pick their own bucket.
- Full buckets expire and a scheduled job deletes them in batches.

## Consequences

- One small locked row update per limited request; only sensitive endpoints are limited, not reads.
- **When to change:** if rate-limited traffic grows enough to load the database, switch the Bucket4j backend to Redis. The filter and the rules stay as they are.
