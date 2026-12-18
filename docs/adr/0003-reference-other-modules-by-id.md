# ADR-0003: Reference other modules' data by id

- Status: accepted
- Date: 2026-12-18

## Context

Legacy entities held `@ManyToOne User user`, and `User` held `@OneToMany` lists of every other entity. That coupled every package to `User`, caused infinite JSON recursion, and made it impossible to reason about any module alone.

## Decision

Entities outside `user` store the owner as a plain `UUID ownerId` column. Referential integrity stays in the database: foreign keys with `ON DELETE CASCADE`. When a module needs user data (for example a recommendation's author name), it asks `UserDirectory` in a single batch call.

## Consequences

- No module imports another module's entity; Spring Modulith verifies it.
- Deleting a user cleans up everything through the database, with no cross-module code.
- Read models that need user data make one batch lookup instead of a JPA join. If that becomes a hot path, a read-side projection can be added inside the consuming module.
