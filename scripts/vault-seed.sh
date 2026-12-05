#!/bin/sh
set -eu

vault kv put secret/dogear/app \
  spring.datasource.username=dogear \
  spring.datasource.password=dogear \
  s3.access-key=dogear \
  s3.secret-key=dogear-local-secret \
  jwt.secret="$(head -c 32 /dev/urandom | base64)"

echo "Seeded secret/dogear/app in Vault at $VAULT_ADDR"
