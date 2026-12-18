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

- starts PostgreSQL from `compose.yaml` automatically (Spring Boot Docker Compose support) and wires the datasource to it;
- applies Flyway migrations;
- uses a development-only JWT secret and a non-`Secure` cookie so it works over plain `http://localhost`.

| URL | |
|---|---|
| http://localhost:8080/swagger-ui.html | Interactive API docs |
| http://localhost:8080/actuator/health | Health |

Port 5432 already taken by another Postgres? Set `WINT_DB_PORT=15432` (any free port) before running. To browse the database with pgAdmin: `docker compose --profile tools up -d`, then http://localhost:5050.

## Test

```bash
./mvnw verify
```

Runs Checkstyle, every test against a throwaway PostgreSQL container (Testcontainers), the architecture rules and the coverage gate. Docker must be running.

| Suite | Covers |
|---|---|
| `AuthFlowIntegrationTest` | Login, rotation, reuse detection, logout, password change |
| `UserIntegrationTest` | Registration, profiles, search, account management |
| `ProfileResourcesIntegrationTest` | Ownership contract shared by skills, curriculums, works and blogs |
| `RecommendationIntegrationTest` | Recommendation rules |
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

## Container image

```bash
docker build -t wint-api .
docker run -p 8080:8080 -e DB_URL=... -e DB_USER=... -e DB_PASSWORD=... -e JWT_SECRET=... wint-api
```
