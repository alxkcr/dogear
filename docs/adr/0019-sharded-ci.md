# 0019 – One gated, sharded CI workflow

**Status:** Accepted · 2026-12-09

## Decision
- **One workflow, `ci.yml`.** A `changes` job (`dorny/paths-filter`) decides which of the `server`, `api-client`, `design-tokens`, `mobile` and `web` job groups run. A change to `openapi.json` or to the workflow itself runs all of them; pushes to `main` always run everything.
- **One required check:** an always-running `ci-ok` gate that fails when any job that ran failed. Skipped job groups never leave a required check pending.
- **Server jobs in parallel:**
  - `server-unit`: unit tests (Surefire, everything not named `*ApiTest`, no Docker)
  - `server-api`: tests that need Docker, all named `*ApiTest` (Failsafe), in a 4-shard matrix by module: `accounts` · `catalog`, `search`, `covers` · `tracking`, `reviews`, `recommendations` · cross-cutting tests (every other `*ApiTest`: migrations, Vault, S3, docs, OpenAPI contract)
  - `server-coverage`: merges the JaCoCo data of all jobs into one report

  Target: about 2 to 2.5 minutes, down from about 6.
- **Maven dependencies resolved once:** a `server-deps` job runs before the server jobs and fills the Maven cache, keyed on `pom.xml`, the wrapper version and `ci.yml`. On a miss it runs `verify` with test filters that match no test method, so every plugin and test provider downloads once. The server jobs only restore that cache and run Maven offline. A cache hit costs a runner start and a lookup; a miss, after a pom or workflow change, adds about a minute.
- **Mobile on pull requests:** typecheck, lint, Jest and `expo-doctor`. Maestro on an Android emulator against the Compose stack runs on pushes to `main` and nightly, not on pull requests.
- **Web on pull requests:** typecheck, lint, tests and an Astro build.

## Alternatives
- **One workflow per project with path filters:** a pull request that touches only `mobile/` would never run the server checks, so requiring them would block it forever. Rejected.
- **Timing-based test splitting:** faster in theory, but shards change between runs and are hard to read. Rejected.
- **Maestro on every pull request:** an emulator plus the whole stack would undo the speed-up. Rejected.
- **Every server job filling the shared Maven cache:** five jobs downloaded from Maven Central at once and got rate-limited (HTTP 429), and the first to finish saved a cache without the plugins the others needed. `dependency:go-offline` misses the Surefire and Failsafe providers, and longer HTTP retries alone only delay the 429. Rejected.
