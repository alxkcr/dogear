# 0012 – Testing strategy

**Status:** Accepted · 2026-12-05 · amended by 0021

| Layer | Tooling | Covers |
|---|---|---|
| Unit | JUnit 5, Mockito, AssertJ | Genre mapping, review rules, recommendation scoring, ISBN normalization |
| Integration | Testcontainers (Postgres, Elasticsearch, Redis, `pgsty/silo` as S3, Mailpit, Vault), WireMock (Open Library, OAuth JWKS) | Repositories, Flyway migrations, indexing, batch jobs, mail, external clients |
| API | RestAssured against the app on a random port | Status codes, payloads, auth, ProblemDetail errors |
| Architecture | Spring Modulith `verify()` | Module boundaries |

JaCoCo reports coverage. Everything runs in GitHub Actions on every pull request, sharded in parallel jobs (ADR-0019). The app adds Jest, React Native Testing Library and Maestro (ADR-0016).
