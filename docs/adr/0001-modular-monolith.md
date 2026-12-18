# ADR-0001: Modular monolith, separate frontend repository

- Status: accepted
- Date: 2026-12-18

## Context

The legacy API was a single Spring Boot app organized by entity, with entities from every package referencing `User` directly. It must become a codebase that can grow in features and traffic. Microservices were considered.

## Decision

Keep **one deployable**, but split it into business modules with boundaries enforced by Spring Modulith (`ModularityTest`):

- each module exposes a small public API in its root package and hides the rest;
- modules reference each other's data by id, not by JPA relation;
- state changes that other modules care about are published as events.

Keep the API and the frontend in **separate repositories**, which is how most teams that would inherit this system are organized.

## Consequences

- One build, one deployment, one database transaction where needed: no distributed-systems cost for a product this size.
- Horizontal scaling works today because the app is stateless (see ADR-0002).
- When a module needs to scale or ship independently (a future feed is the likely candidate), it can be extracted with the strangler-fig pattern: its public API becomes an HTTP/messaging contract and its events move to a broker. The module boundaries make that a mechanical change.
- The API contract between repositories must be versioned (`/api/v1`) and published (OpenAPI).
