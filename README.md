# Wint API

[![CI](https://github.com/Igorrosiak/Wint-API/actions/workflows/ci.yml/badge.svg)](https://github.com/Igorrosiak/Wint-API/actions/workflows/ci.yml)

REST API for **Wint**, a social network where tech professionals publish their portfolio and talk about their work. The web app is in [Wint-Frontend](https://github.com/Igorrosiak/Wint-Frontend).

![The Wint feed, served by this API](docs/images/feed.png)

> **An old project, rebuilt to the standard I work at today.** Wint started in 2022 as a course project. In 2026 I treated it like an inherited production system: catalogued every issue, proved the critical bugs with tests *before* touching them, then moved it to a modular architecture with rules the build enforces. The original code is preserved at tag [`legacy-baseline`](../../tree/legacy-baseline); the [modernization log](docs/modernization-log.md) maps each problem to its fix.

| | Before (`legacy-baseline`) | Now |
|---|---|---|
| Platform | Java 17, Spring Boot 3.1 | Java 25, Spring Boot 4.2 |
| Structure | Entities as API contracts, services returning `ResponseEntity` | Modular monolith, boundaries checked by the build |
| Schema | `ddl-auto=update`, dates as free text | Flyway, with the legacy data migrated in place |
| Sessions | Token store in memory | Stateless JWTs, rotating refresh tokens with reuse detection |
| Tests | One, checking that the app starts | 165 unit, integration and architecture tests, ~94% line coverage |

**Stack:** Java 25 · Spring Boot 4.2 · Spring Security (OAuth2 Resource Server) · JPA/Hibernate · PostgreSQL · Flyway · Spring Modulith · OpenTelemetry · Testcontainers · ArchUnit · GitHub Actions

## Highlights

- **Modular monolith** with boundaries verified on every build ([architecture](docs/architecture.md), [ADR-0001](docs/adr/0001-modular-monolith.md))
- **Stateless auth**: short-lived JWTs and rotating refresh tokens with reuse detection ([authentication](docs/authentication.md))
- **Social features built to scale**: feed with keyset pagination, trigger-maintained counters, rate limits shared across instances, media in object storage, live notifications over SSE relayed between instances ([ADR-0005](docs/adr/0005-feed-and-keyset-pagination.md) to [0009](docs/adr/0009-live-events-and-notifications.md)), direct messages pushed over WebSocket ([ADR-0015](docs/adr/0015-direct-messages-over-websocket.md))
- **Zero-touch upgrade of legacy databases**: Flyway baseline plus in-place data migration, tested with legacy-shaped data ([ADR-0004](docs/adr/0004-baseline-legacy-schema.md))
- **Load tested** with k6: reads, writes and live direct messages, with baseline numbers and a race the tests found ([performance](docs/performance.md))
- **Quality gates that fail the build**: no god files, layering, module boundaries, ≥ 80% coverage ([rules](docs/architecture-rules.md))

## Quick start

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local   # needs JDK 25 + Docker
```

Starts PostgreSQL and object storage with demo data (sign in as `demo@wint.dev` / `wint-demo-2026`). API docs at http://localhost:8080/swagger-ui.html; testing, observability and configuration in [local development](docs/local-development.md).

To see it working with the web app, needing only Docker: [Wint-Frontend, "Try it"](https://github.com/Igorrosiak/Wint-Frontend#try-it).
