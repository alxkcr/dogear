# Backups

Every night a backup container dumps Postgres, takes a Vault Raft snapshot and uploads both to a private R2 bucket, which keeps 14 days of backups (ADR 0011). This page covers what it does, how to set it up in production and how to restore.

## What it does

The image lives in [`server/deploy/backup/`](../server/deploy/backup). By default it runs `schedule`, which starts `backup` every day at `BACKUP_TIME` (UTC) and logs to stdout. A failed run is logged and the next one runs the following night.

One `backup` run:

1. Logs in to Vault with the AppRole `dogear-backup` and reads `secret/backup`.
2. Runs `pg_dump --format=custom` and uploads the dump to `postgres/<timestamp>.dump`.
3. Takes a Raft snapshot through `GET /v1/sys/storage/raft/snapshot` and uploads it to `vault/<timestamp>.snap`.
4. Deletes the objects under `postgres/` and `vault/` whose timestamp is more than `BACKUP_RETENTION_DAYS` old. Other object names are left alone.

Timestamps are UTC, such as `2026-12-11T030000Z`. A run stops at the first failing step, so a failed run uploads no snapshot and never deletes anything.

Elasticsearch is not backed up: it is rebuilt from Postgres ([search reindex](search.md#reindexing)). Covers are already in R2 and can be fetched again.

### Why the script prunes instead of an R2 lifecycle rule

R2 can expire objects after 14 days with a lifecycle rule. That rule keeps deleting while backups are failing, so two weeks of unnoticed failures leave no backup at all. The script deletes only after a run has uploaded both new files, so the last good backups survive any outage. Pruning in the script also works the same on silo in the tests and keeps the retention in the repo instead of the dashboard. The price is that the R2 token needs delete rights, which R2's *Object Read & Write* tokens have anyway.

## Configuration

Environment variables, none of them secret:

| Variable | Default | Notes |
|---|---|---|
| `VAULT_ADDR` | none | `http://vault:8200` in Compose |
| `VAULT_ROLE_ID`, `VAULT_SECRET_ID` | none | AppRole `dogear-backup`, from the server's `.env` |
| `PGHOST`, `PGDATABASE` | none | `postgres`, `dogear` |
| `BACKUP_S3_ENDPOINT` | none | `https://<account-id>.r2.cloudflarestorage.com` |
| `BACKUP_S3_BUCKET` | none | `dogear-backups` |
| `BACKUP_S3_PROVIDER` | `Cloudflare` | rclone S3 provider; the tests use `Minio` for silo |
| `BACKUP_RETENTION_DAYS` | `14` | |
| `BACKUP_TIME` | `03:00` | UTC, `HH:MM` |

Secrets, in the KV v2 secret `secret/backup`:

| Key | Used for |
|---|---|
| `postgres.username`, `postgres.password` | Read-only Postgres login for `pg_dump` |
| `s3.access-key`, `s3.secret-key` | R2 token for the backup bucket |

The policy `dogear-backup` ([`dogear-backup-policy.hcl`](../server/deploy/vault/dogear-backup-policy.hcl)) grants `read` on `secret/data/backup` and on `sys/storage/raft/snapshot`, nothing else. The app's policy covers `secret/data/dogear/*` only, so the app cannot read the backup credentials.

## Production setup

These steps run once, on the server and in the Cloudflare dashboard.

1. **Create the bucket** `dogear-backups` in R2. Leave it private: no custom domain, no public `r2.dev` URL. Add no lifecycle rule (see above).
2. **Create an R2 API token** with *Object Read & Write* on `dogear-backups` only. It must not reach the public covers bucket.
3. **Create a read-only Postgres role:**

   ```sh
   docker compose exec postgres psql -U dogear -d dogear \
     -c "CREATE ROLE dogear_backup LOGIN PASSWORD '<password>' IN ROLE pg_read_all_data"
   ```

4. **Create the AppRole** by running `server/deploy/vault/setup-approle.sh` ([Vault](vault.md#production-setup)). It creates `dogear-backup` next to the app's role.
5. **Write the secrets:**

   ```sh
   vault kv put secret/backup \
     postgres.username=dogear_backup postgres.password=<password> \
     s3.access-key=<access key id> s3.secret-key=<secret access key>
   ```

6. **Add the role ID and a secret ID to the server's `.env`**, next to the app's, and keep it `chmod 600`:

   ```sh
   echo "BACKUP_VAULT_ROLE_ID=$(vault read -field=role_id auth/approle/role/dogear-backup/role-id)" >> .env
   echo "BACKUP_VAULT_SECRET_ID=$(vault write -f -field=secret_id auth/approle/role/dogear-backup/secret-id)" >> .env
   chmod 600 .env
   ```

7. **Add the service** to the production Compose file:

   ```yaml
   backup:
     build: deploy/backup
     restart: unless-stopped
     stop_grace_period: 10m
     environment:
       VAULT_ADDR: http://vault:8200
       VAULT_ROLE_ID: ${BACKUP_VAULT_ROLE_ID}
       VAULT_SECRET_ID: ${BACKUP_VAULT_SECRET_ID}
       PGHOST: postgres
       PGDATABASE: dogear
       BACKUP_S3_ENDPOINT: https://<account-id>.r2.cloudflarestorage.com
       BACKUP_S3_BUCKET: dogear-backups
     depends_on:
       - postgres
       - vault
   ```

8. **Run one backup now** and check that both files appear in the bucket:

   ```sh
   docker compose run --rm backup backup
   ```

`stop_grace_period` lets a running backup finish when the container is stopped. Failures show only in the container's log (`docker compose logs backup`): nothing alerts yet, so check the bucket now and then. A Vault that is still sealed after a reboot fails every run until it is unsealed.

## Restoring

Download the files to restore from the R2 dashboard (bucket `dogear-backups`, *Objects*), the newest `postgres/*.dump` and `vault/*.snap` unless you need an older state. Run the commands on the server from the folder with the production Compose file. The Vault commands assume the `vault` service sets `VAULT_ADDR=http://127.0.0.1:8200`, as the local Compose file does.

### Postgres

1. Stop the app so nothing writes during the restore: `docker compose stop app`.
2. Replace the database with an empty one:

   ```sh
   docker compose exec postgres dropdb -U dogear --force dogear
   docker compose exec postgres createdb -U dogear dogear
   ```

3. Restore the dump. `--no-owner` makes the restoring user `dogear` the owner of every object:

   ```sh
   docker compose exec -T postgres pg_restore --no-owner -U dogear -d dogear < <timestamp>.dump
   ```

4. Start the app with `docker compose start app`. Flyway finds the schema at the dump's version and applies newer migrations, if any.
5. Rebuild the search index from Postgres ([search reindex](search.md#reindexing)).

### Vault

A Raft snapshot holds all of Vault's data, encrypted with the original cluster's keys. After a restore, Vault uses the **original** unseal keys and root token from the password manager.

1. If Vault's data is lost, start a fresh Vault with Raft storage, initialize it with throwaway keys and unseal it:

   ```sh
   docker compose exec vault vault operator init -key-shares=1 -key-threshold=1
   docker compose exec vault vault operator unseal <throwaway unseal key>
   ```

2. Copy the snapshot into the container and restore it with the throwaway root token. `-force` is needed because the snapshot comes from another cluster; drop it when restoring into the same, still initialized Vault:

   ```sh
   docker compose cp <timestamp>.snap vault:/tmp/vault.snap
   docker compose exec -e VAULT_TOKEN=<throwaway root token> vault \
     vault operator raft snapshot restore -force /tmp/vault.snap
   ```

3. Vault stays unsealed after the restore. If `vault status` shows it sealed, or after its next restart, unseal it with the original keys: `docker compose exec vault vault operator unseal`, once per key up to the threshold.
4. Check that the secrets are back with the original root token: `docker compose exec -e VAULT_TOKEN=<original root token> vault vault kv get secret/dogear/app`. The AppRole role and secret IDs in `.env` are part of the snapshot and stay valid.
5. Restart the app and the backup container: `docker compose restart app backup`.

## Tests

`BackupApiTest` builds the image and runs it once against Testcontainers Postgres, silo and a Vault with Raft storage, logging in through the AppRole that `setup-approle.sh` creates. It restores the uploaded dump into a fresh Postgres and the snapshot into a fresh Vault, unsealed with the original key, and checks that the data is back. It also checks that backups older than 14 days are deleted and that a failed run deletes nothing.

The restore steps above were last run by hand on 2026-12-11, against local containers (Postgres, silo and a Raft Vault) instead of R2: a backup, the Postgres restore over a changed database, the Vault restore into a Vault with lost data, and a backup from the restored Vault with the old AppRole credentials.
