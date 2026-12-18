# ADR-0004: Baseline the legacy schema in Flyway and migrate data in place

- Status: accepted
- Date: 2026-12-18

## Context

The legacy schema was created by Hibernate `ddl-auto=update`: no history, free-text dates in two formats, an ordinal enum, a free-text author column, and generated constraint names that differ per database. Existing databases must be upgraded without manual steps.

## Decision

- `V1__legacy_schema.sql` reproduces the legacy schema. Fresh databases run it; existing ones are **baselined** at V1 (`baseline-on-migrate`) and skip it.
- `V2__modernize_schema.sql` converts data in place: it discovers legacy foreign keys at runtime instead of assuming their names, parses both date formats the old frontend produced, drops only rows that could never have been valid, and adds the constraints the domain relies on.
- Hibernate runs with `ddl-auto=validate`, so the code fails fast if it drifts from the schema.
- `LegacyDataMigrationTest` seeds legacy-shaped rows and asserts the result.

## Consequences

- Upgrading any environment is `start the new version`.
- Every future schema change is a reviewed, versioned migration.
