# Local development

## Prerequisites

- JDK 25 (any distribution)
- Docker (Docker Desktop on Windows/macOS)

Maven comes with the wrapper (`./mvnw`).

## Run

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local
```

The `local` profile:

- starts PostgreSQL, S3Mock (object storage for photos) and Mailpit (catches every email; inbox at http://localhost:8025) from `compose.yaml` automatically (Spring Boot Docker Compose support) and wires the app to them;
- applies Flyway migrations, plus **demo data**: ten fictional people with posts, follows, likes and comments. Sign in as `demo@wint.dev` / `wint-demo-2026` (every demo user has that password, e.g. `marinacosta@wint.dev`). `moderacao@wint.dev` is a moderator and sees the report queue;
- uses a development-only JWT secret and a non-`Secure` cookie so it works over plain `http://localhost`.

| URL | |
|---|---|
| http://localhost:8080/swagger-ui.html | Interactive API docs |
| http://localhost:8080/actuator/health | Health |

Port 5432 or 9090 already taken? Set `WINT_DB_PORT` / `WINT_S3_PORT` to any free port before running.

### Observability

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=local,observability
```

Also starts Grafana's LGTM stack (OpenTelemetry collector, Prometheus, Tempo, Loki) and sends metrics and traces to it. Open Grafana at http://localhost:3000 → Explore: **Tempo** for request traces (HTTP → SQL spans), **Prometheus** for metrics such as `http_server_requests`, `wint_posts_published` or `wint_follows_created`.

 To browse the database with pgAdmin: `docker compose --profile tools up -d`, then http://localhost:5050.

## Test

```bash
./mvnw verify
```

Runs Checkstyle, every test against throwaway PostgreSQL and S3Mock containers (Testcontainers), the architecture rules and the coverage gate. Docker must be running.

| Suite | Covers |
|---|---|
| `AuthFlowIntegrationTest` | Login, rotation, reuse detection, logout, password change |
| `UserIntegrationTest` | Registration, profiles, search, account management |
| `ProfileResourcesIntegrationTest` | Ownership contract shared by skills, curriculums, works and blogs |
| `RecommendationIntegrationTest` | Recommendation rules |
| `NetworkIntegrationTest` | Follows, stats, cursor pagination, suggestions |
| `PostIntegrationTest` | Posts, feed, likes, comments, counters under cascades |
| `AvatarIntegrationTest` | Photo validation, re-encoding, storage and serving |
| `RateLimitIntegrationTest` | Token buckets and 429 |
| `LocalDemoDataTest` | Demo data still applies to the current schema |
| `LegacyDataMigrationTest` | V1 → V2 migration of legacy-shaped data |
| `ArchitectureTest`, `ModularityTest` | Architecture rules |
| `OpenApiContractTest` | Published contract consumed by the frontend |

## Configuration

| Variable | Default | Notes |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/wint` | |
| `DB_USER` / `DB_PASSWORD` | `postgres` / *(empty)* | |
| `JWT_SECRET` | *(none)* | **Required** outside `local`; at least 32 characters |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Comma-separated |
| `COOKIE_SECURE` | `true` | `false` only for plain-HTTP development |
| `STORAGE_BUCKET` / `STORAGE_REGION` | `wint-media` / `us-east-1` | Object storage for photos |
| `STORAGE_ENDPOINT` | *(empty: AWS S3)* | Set for S3-compatible stores (R2, S3Mock); credentials from `STORAGE_ACCESS_KEY` / `STORAGE_SECRET_KEY` or the AWS default chain |
| `OTLP_METRICS_ENABLED` | `false` | Export metrics over OTLP (`OTEL_EXPORTER_OTLP_ENDPOINT` and the standard OpenTelemetry variables apply) |
| `TRACING_SAMPLING_PROBABILITY` | `0.1` | Share of requests traced |
| `APP_URL` | `http://localhost:5173` | Public address of the web app: links in emails, résumés and public pages |
| `GITHUB_TOKEN` | *(empty)* | Optional GitHub token (no scopes needed): raises GitHub's limit from 60 to 5,000 requests an hour ([ADR-0013](adr/0013-github-integration.md)) |

## Container image

```bash
docker build -t wint-api .
docker run -p 8080:8080 -e DB_URL=... -e DB_USER=... -e DB_PASSWORD=... -e JWT_SECRET=... wint-api
```
