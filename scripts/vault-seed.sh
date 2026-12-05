#!/bin/sh
set -eu

: "${VAULT_ADDR:=http://127.0.0.1:8200}"
: "${VAULT_TOKEN:=dogear-dev-root}"
export VAULT_ADDR VAULT_TOKEN

until vault status >/dev/null 2>&1; do
  sleep 1
done

vault kv put secret/dogear \
  spring.datasource.username=dogear \
  spring.datasource.password=dogear \
  spring.mail.host=mailpit \
  spring.mail.port=1025 \
  dogear.s3.endpoint=http://silo:9000 \
  dogear.s3.access-key=dogear \
  dogear.s3.secret-key=dogear-local-secret \
  dogear.jwt.secret="$(head -c 32 /dev/urandom | base64)"

echo "Seeded secret/dogear in Vault at $VAULT_ADDR"
