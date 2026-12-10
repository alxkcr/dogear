#!/bin/sh
set -eu -o pipefail

: "${VAULT_ADDR:?}" "${VAULT_ROLE_ID:?}" "${VAULT_SECRET_ID:?}"
: "${PGHOST:?}" "${PGDATABASE:?}"
: "${BACKUP_S3_ENDPOINT:?}" "${BACKUP_S3_BUCKET:?}"

log() {
  echo "$(date -u +%Y-%m-%dT%H:%M:%SZ) $*"
}

vault_get() {
  path="$1"
  shift
  curl -fsS --retry 3 -H "X-Vault-Token: $vault_token" "$VAULT_ADDR/v1/$path" "$@"
}

work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
stamp="$(date -u +%Y-%m-%dT%H%M%SZ)"

vault_token="$(jq -n --arg role_id "$VAULT_ROLE_ID" --arg secret_id "$VAULT_SECRET_ID" \
    '{role_id: $role_id, secret_id: $secret_id}' \
  | curl -fsS --retry 3 -d @- "$VAULT_ADDR/v1/auth/approle/login" \
  | jq -er .auth.client_token)"

vault_get secret/data/backup -o "$work/secrets.json"
secret() {
  jq -er --arg key "$1" '.data.data[$key]' "$work/secrets.json"
}

PGUSER="$(secret postgres.username)"
PGPASSWORD="$(secret postgres.password)"
export PGUSER PGPASSWORD

export RCLONE_CONFIG=/dev/null
export RCLONE_CONFIG_STORE_TYPE=s3
export RCLONE_CONFIG_STORE_PROVIDER="${BACKUP_S3_PROVIDER:-Cloudflare}"
export RCLONE_CONFIG_STORE_ENDPOINT="$BACKUP_S3_ENDPOINT"
export RCLONE_CONFIG_STORE_REGION=auto
export RCLONE_CONFIG_STORE_NO_CHECK_BUCKET=true
RCLONE_CONFIG_STORE_ACCESS_KEY_ID="$(secret s3.access-key)"
RCLONE_CONFIG_STORE_SECRET_ACCESS_KEY="$(secret s3.secret-key)"
export RCLONE_CONFIG_STORE_ACCESS_KEY_ID RCLONE_CONFIG_STORE_SECRET_ACCESS_KEY

bucket="store:$BACKUP_S3_BUCKET"

pg_dump --format=custom --file="$work/postgres.dump"
rclone copyto "$work/postgres.dump" "$bucket/postgres/$stamp.dump"
log "Uploaded postgres/$stamp.dump"

vault_get sys/storage/raft/snapshot -o "$work/vault.snap"
rclone copyto "$work/vault.snap" "$bucket/vault/$stamp.snap"
log "Uploaded vault/$stamp.snap"

cutoff="$(date -u -d "@$(($(date +%s) - ${BACKUP_RETENTION_DAYS:-14} * 86400))" +%Y-%m-%dT%H%M%SZ)"
for prefix in postgres vault; do
  rclone lsf --files-only "$bucket/$prefix/" \
    | awk -v cutoff="$cutoff" '/^[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]T[0-9][0-9][0-9][0-9][0-9][0-9]Z\./ && $0 < cutoff' \
    | while read -r name; do
        rclone deletefile "$bucket/$prefix/$name"
        log "Deleted $prefix/$name"
      done
done
