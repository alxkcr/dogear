# 0010 – HashiCorp Vault for secrets

**Status:** Accepted · 2026-12-05

## Context
Production needs database, R2, SMTP, JWT, Apple and Google secrets. HCP Vault Secrets, HashiCorp's hosted option, shut down on 2026-07-01. Vault is licensed under BSL 1.1, which does not restrict self-hosted internal use.

## Decision
- Self-hosted **Vault Community**, single node with integrated Raft storage, read by the app through Spring Cloud Vault 5.1 (Spring Cloud 2026.0 "Paddington", the train for Boot 4.2), with Spring Vault pinned to >= 4.1.2 for CVE-2026-41698.
- **Unseal** manually after reboots; keys live in the operator's password manager. The app retries and reports not-ready until Vault is unsealed.
- The app authenticates with **AppRole** under a read-only policy on `secret/dogear/*` (KV v2). The role ID and secret ID are the only values in a `chmod 600` `.env` on the server.
- **Locally**, Docker Compose runs Vault in dev mode, seeded by a script. **Automated tests** take connection details from Testcontainers directly; one dedicated Testcontainers test verifies Vault wiring.
- A Raft snapshot is included in the nightly backup.
- **Later (M8):** dynamic Postgres credentials via the database secrets engine.

## Alternatives
- **`.env` file only:** simplest, but no audit trail or rotation path.
- **OpenBao:** MPL-licensed Linux Foundation fork with a near-identical API. A valid swap; Vault chosen for recognition.
- **Cloud KMS auto-unseal:** needs a cloud account for one feature. Rejected for now.
