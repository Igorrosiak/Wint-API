# Architecture rules

Every rule runs in `./mvnw verify`, locally and in CI. A pull request that breaks one does not pass the build. If a rule is wrong for a case, change the rule in a reviewed PR and explain why in it, rather than suppressing it inline.

| # | Rule | Why | Enforced by |
|---|---|---|---|
| R1 | **No god files**: ≤ 250 lines per file, ≤ 30 lines per method, cyclomatic complexity ≤ 8, ≤ 20 methods per class, ≤ 7 parameters | Small units are easier to review, test and replace | Checkstyle (`config/checkstyle/checkstyle.xml`) |
| R2 | Layers flow `web → application → domain`, never backwards | Business logic stays independent of delivery | ArchUnit `layers` |
| R3 | The application layer doesn't know HTTP (`org.springframework.http`, `org.springframework.web`, servlets) | Services return data and throw domain exceptions; HTTP mapping happens once, in `GlobalExceptionHandler` | ArchUnit `applicationIsHttpAgnostic` |
| R4 | Controllers never touch repositories or entities | Entities are not API contracts (the legacy API leaked password hashes this way) | ArchUnit `controllersDoNotUseRepositories` |
| R5 | Modules use only each other's public API and have no cycles | Modules can evolve, or be extracted, independently | Spring Modulith `ModularityTest` |
| R6 | Constructor injection only | Explicit dependencies; objects are testable without Spring | ArchUnit `noFieldInjection` |
| R7 | No `catch (Exception)`, `catch (RuntimeException)` or `catch (Throwable)` | The legacy code swallowed every error into empty 400/500 responses | Checkstyle `IllegalCatch` |
| R8 | Line coverage ≥ 80% | Refactoring needs a safety net; the current suite sits around 96% | JaCoCo `check` |
| R9 | Placement and naming: `*Controller` in `web`, `@Service` in `application`, `@Entity` in `domain` | Anyone can find anything | ArchUnit |
| R10 | No `System.out`, no `java.util.logging` | One logging pipeline | Checkstyle + ArchUnit |
| R11 | The published OpenAPI contract has no internal parameters, response fields are marked required, and nullable fields (JSpecify `@Nullable`) are published as nullable | The frontend generates its client from this contract | `OpenApiContractTest` |

## Running a single gate

```bash
./mvnw checkstyle:check                         # R1, R7, R10
./mvnw test -Dtest='ArchitectureTest,ModularityTest'   # R2–R6, R9
./mvnw test -Dtest=OpenApiContractTest                 # R11
./mvnw verify                                   # everything, including R8
```

The JaCoCo HTML report is written to `target/site/jacoco/index.html`.
