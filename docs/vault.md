# Vault

The app reads its secrets from HashiCorp Vault through Spring Cloud Vault (ADR 0010). This page covers what it reads, how it logs in, and how to set Vault up for production.

## What the app reads

All secrets sit in one KV v2 secret, `secret/dogear/app`. Each key is a Spring property name and its value overrides `application.yaml`, while environment variables still win over it.

| Key | Used for |
|---|---|
| `spring.datasource.username`, `spring.datasource.password` | Postgres login |
| `spring.data.redis.password` | Redis password, the same as Redis's `requirepass` (see [cache](cache.md#production)) |
| `dogear.jwt.private-key`, `dogear.jwt.public-key` | Access-token signing key pair (PEM, ADR 0007) |
| `dogear.admin.password` | Bootstrap admin account |
| `spring.mail.username`, `spring.mail.password` | SMTP login for verification emails (prod only; Mailpit locally needs none) |
| `dogear.covers.storage.access-key`, `dogear.covers.storage.secret-key` | Cover bucket (Cloudflare R2, see [covers.md](covers.md)) |
| `dogear.apple.private-key` | Sign in with Apple key (`.p8`), see [social login](social-login.md#setting-up-apple); not in the local seed |

Values that are not secret, such as the datasource URL, the admin email and the SMTP host (`SPRING_MAIL_HOST`), stay in environment variables. The `prod` profile sends mail on port 587 with STARTTLS required and SMTP authentication.

## Profiles

Vault is off unless a profile turns it on, so the test suite and `cd server && ./mvnw spring-boot:test-run` never need it.

| Profile | Login | Configured in |
|---|---|---|
| none | Vault disabled | `application.yaml` |
| `local` | dev root token `dogear-dev-root` | `application-local.yaml`, used by Docker Compose |
| `prod` | AppRole, from `VAULT_ROLE_ID` and `VAULT_SECRET_ID` | `application-prod.yaml` |

Set the Vault address with `SPRING_CLOUD_VAULT_URI`. The default is `http://localhost:8200`.

## Startup and readiness

- **Startup:** while Vault is unreachable or sealed, the app retries every Vault request with exponential backoff (0.5 s, doubling, at most 10 s between tries). It gives up once `dogear.vault.startup-timeout` (default `10m`) has passed since it first contacted Vault, and exits. Until then it serves nothing, so the container is not healthy. The retry warnings are written to the log once startup completes.
- **Running:** the app has its secrets already and does not retry while it runs. `GET /actuator/health/readiness` includes Vault's health and returns `503` while Vault is sealed or unreachable. It goes back to `200` on its own once Vault is unsealed. The `local` and `prod` profiles add Vault to the readiness group. Liveness (`/actuator/health/liveness`) ignores Vault, so a sealed Vault never gets the app restarted.

The app's Vault client, at startup and afterwards, uses the JVM's default trust store: custom `spring.cloud.vault.ssl.*` settings are not applied, so Vault needs a certificate from a public CA or plain HTTP on the internal network.

## Production setup

These steps run once, on the server, with an admin token. The files they use live in [`server/deploy/vault/`](../server/deploy/vault).

1. **Initialize and unseal** Vault with integrated Raft storage. Keep the unseal keys and the root token in the password manager, never on the server.
2. **Create the policies and the AppRoles:**

   ```sh
   server/deploy/vault/setup-approle.sh
   ```

   The script enables KV v2 at `secret/` and the AppRole auth method if they are missing. It writes the policy `dogear-app` from [`dogear-app-policy.hcl`](../server/deploy/vault/dogear-app-policy.hcl) and creates the role `dogear` bound to it. It also creates the role `dogear-backup` for the nightly backup, with its own policy ([backups](backups.md)). It is safe to run again.

   The policy grants `read` on `secret/data/dogear/*` and nothing else: the app can read its secrets but cannot list, write, delete or read version metadata.

   The role issues tokens valid for 1 h, renewed by the app up to 24 h, after which it logs in again. The secret ID does not expire and can be used repeatedly, so the app can log in again after every restart.

3. **Write the secrets:**

   ```sh
   vault kv put secret/dogear/app \
     spring.datasource.username=... spring.datasource.password=... \
     spring.data.redis.password=... \
     dogear.jwt.private-key=@private.pem dogear.jwt.public-key=@public.pem \
     dogear.admin.password=... \
     spring.mail.username=... spring.mail.password=... \
     dogear.covers.storage.access-key=... dogear.covers.storage.secret-key=... \
     dogear.apple.private-key=@AuthKey_<key-id>.p8
   ```

4. **Hand the app its credentials.** The production Compose file sets `SPRING_PROFILES_ACTIVE=prod` and `SPRING_CLOUD_VAULT_URI`, which are not secret. The role ID and a fresh secret ID are the only values in the server's `.env` (`chmod 600`):

   ```sh
   echo "VAULT_ROLE_ID=$(vault read -field=role_id auth/approle/role/dogear/role-id)"
   echo "VAULT_SECRET_ID=$(vault write -f -field=secret_id auth/approle/role/dogear/secret-id)"
   ```

## Operations

- **After a reboot**, unseal Vault with `vault operator unseal`, entering the threshold number of keys. The app finishes starting, or turns ready again, by itself.
- **Rotate the secret ID:** create a new one as in step 4, update `.env`, restart the app, then revoke the old one with `vault write auth/approle/role/dogear/secret-id/destroy secret_id=<old>`.
- **Change a secret:** `vault kv patch secret/dogear/app <key>=<value>`, then restart the app. It reads secrets only at startup.

## Tests

`VaultSecretsApiTest` is the app's Vault test. It starts a Testcontainers Vault, runs `setup-approle.sh` and the policy from `server/deploy/vault/`, and starts the app with the `prod` profile. It checks that secrets resolve through AppRole, that readiness follows Vault's seal state, and that startup waits for an unseal and gives up after the timeout.

`BackupApiTest` also runs `setup-approle.sh`, against a Vault with Raft storage ([backups](backups.md#tests)).
