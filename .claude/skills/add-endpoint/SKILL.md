---
name: add-endpoint
description: Add or change a REST endpoint in Wint API, or create a new module, following its layers, security, errors, contract and tests. Use for any new route, use case or profile section.
---

# Add an endpoint

Read a similar one first: `skill` for resources owned by a user, `network` for cursor lists and idempotent writes, `moderation` for admin routes.

1. **Pick the module.** Extend an existing one unless the concept has its own data and rules. A new module is a package under `com.wint`; put in its root only what other modules need, usually nothing.
2. **Domain.** An entity extending `BaseEntity`, and a repository. For the table, follow the `add-migration` skill.
3. **Application.** Request record with Bean Validation (sizes equal to the column lengths), response record with `from(entity)`, and a `@Service`. Mark reads `@Transactional(readOnly = true)`. Check the owner with `Ownership.require`. Mark response fields that may be null with JSpecify `@Nullable`, since the generated client depends on it.
4. **Web.** A package-private controller that only maps HTTP. The caller arrives as `@CurrentUserId UUID`, never in the path or body.
5. **Access.** In `SecurityConfig`, everything needs a token except the listed paths. Check these on purpose:
   - a `GET` under a `PUBLIC_READS` path is **public**;
   - `/api/v1/users/me/**` and `/api/v1/admin/**` are already protected.
6. **Visibility.** If it shows someone's content, decide what blocked people, inactive accounts and hidden posts mean for it. Filter in the query, not after it, or pages come out short.
7. **Abuse.** A write that creates rows, sends email or notifies someone needs a rule in `wint.rate-limit.rules` in `application.yml`, with `key: user`.
8. **Errors.** Codes go to both message files. `BusinessRuleException` is 422, `ConflictException` 409, `ForbiddenException` 403, `NotFoundException` 404.
9. **Tests.** Extend `IntegrationTest` and create people with `users().signUp()`; the database is shared, so assert only on your own data. Cover success, no token (401), someone else's resource (403), invalid input (400) and each business rule.
10. **Docs.** Add the route to `docs/api.md`; if there is a new module, table or event, also to `docs/architecture.md` and `docs/domain-model.md`.

Finish with `./mvnw verify`, then tell the user whether the contract changed. If it did, Wint-Frontend needs its `sync-api-contract` skill.
