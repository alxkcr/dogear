# 0015 – Monorepo for server, mobile and web

**Status:** Accepted · 2026-12-09

## Decision
- **One repository, three projects:** the API moves to `server/` (with `git mv`, so history stays intact), the Expo app lives in `mobile/` and the companion website in `web/`. ADRs, the glossary, CLAUDE.md, AGENTS.md and `.github/` stay at the root.
- **Compose moves with the server:** `server/compose.yaml`, so the local stack starts with `cd server && docker compose up`.
- **JavaScript workspaces:** a root `package.json` declares npm workspaces `mobile`, `web`, `packages/api-client` and `packages/design-tokens`.
- **One API contract:** `openapi.json` is committed. A server test fails when the live spec differs from it, and `packages/api-client` generates its types from it (`openapi-typescript` and `openapi-fetch`). A breaking API change shows up as a diff in the same pull request.
- **READMEs:** the root README pitches the whole product for a skimming reader, with app screenshots and a walkthrough GIF first. `server/`, `mobile/` and `web/` each get a short README on how to run them.

## Alternatives
- **Separate `dogear-app` repository:** clean per-project CI, but the contract between API and app would live in two places and drift. Rejected.
- **Keep the API at the root and add `mobile/` beside it:** mixes Maven and npm files at the top level and makes path filtering in CI fragile. Rejected.

## Consequences
CI needs path filters (ADR-0019). Every doc and script that assumes the API at the repo root must be updated in the move.
