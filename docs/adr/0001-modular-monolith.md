# 0001 – Modular monolith with Spring Modulith

**Status:** Accepted · 2026-12-05

## Context
Dogear has several distinct capabilities: catalog, search, covers, accounts, tracking, reviews and recommendations. It is built and run by one person on one server.

## Decision
One deployable Spring Boot application, packaged by feature (`catalog`, `search`, `covers`, `accounts`, `tracking`, `reviews`, `recommendations`). Modules talk only through public APIs and application events. A Spring Modulith `verify()` test enforces the boundaries in CI.

## Alternatives
- **Microservices:** network calls, distributed transactions and N deployments for one developer and no scaling need. Rejected.
- **Layered packages** (`controller/`, `service/`, `repository/`): hides the domain and lets every class reach everything. Rejected.

## Consequences
Clear seams make extracting a service later possible but not necessary. Cross-module work uses events, which also give us the outbox (see 0002).
