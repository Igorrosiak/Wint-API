# Wint API

REST API of a social network for tech professionals: Java 25, Spring Boot 4.2, PostgreSQL, one modular monolith. The web app is a separate repository, Wint-Frontend, usually checked out next to this one.

## Commands

```bash
./mvnw verify                                          # everything CI runs; needs Docker (Testcontainers)
./mvnw test -Dtest=PostIntegrationTest                 # one test class
./mvnw test -Dtest='ArchitectureTest,ModularityTest'   # boundaries and layers, fast feedback
./mvnw checkstyle:check                                # file and method size, complexity, banned catches
./mvnw spring-boot:run -Dspring-boot.run.profiles=local  # API on :8080 with containers and demo data
```

A change is done when `./mvnw verify` passes.

## Where things go

- `com.wint.<module>` holds the module's public API; `web`, `application` and `domain` are internal. Another module may use only the root package. Read `docs/architecture.md` before adding a dependency between modules.
- Dependencies between modules have no cycles. To react to something in another module, listen to its event with `@ApplicationModuleListener`; listeners must tolerate running twice, because events are redelivered after a crash.
- Entities outside `user` keep the owner as a `UUID ownerId`, never a relation to `User`. For names and photos, ask `UserDirectory` once for the whole list.

## Conventions the build does not check

- Two-space indentation. Constructor injection through `@RequiredArgsConstructor`. Requests and responses are records.
- Entities have no setters: a static `create` and methods named after the intention.
- Throw a `WintException` subclass with a stable code (`follow.self`) and add `error.<code>` to both `messages/errors.properties` and `errors_pt.properties`.
- Clients never choose a sort column. Growing lists use `CursorRequest` and `CursorPage`.
- No network or storage call while a database transaction is open.
- Anything shared between requests lives in PostgreSQL or object storage: several instances run at once.
- Comments explain why, not what. Code, comments and docs are in English; text for users exists in English and Portuguese.

## Limits

- Never edit a migration that is already on `main`; add a new one.
- Do not suppress a build rule inline. If a rule is wrong, change it in its own commit and explain why.
- A decision that is hard to reverse gets an ADR in `docs/adr/`, in the format of the existing ones.
- Changing a request or response changes the front end's contract: say so, and pair it with a Wint-Frontend branch of the same name. Its CI tests against the API branch with that name. This one merges first.

`main` takes changes only through a pull request with green CI. Commits follow `type(scope): summary`.
