#!/bin/sh
set -eu

policies="$(dirname "$0")"

if ! vault secrets list -format=json | grep -q '"secret/"'; then
  vault secrets enable -path=secret -version=2 kv
fi

if ! vault auth list -format=json | grep -q '"approle/"'; then
  vault auth enable approle
fi

vault policy write dogear-app "$policies/dogear-app-policy.hcl"
vault policy write dogear-backup "$policies/dogear-backup-policy.hcl"

vault write auth/approle/role/dogear \
  token_policies=dogear-app \
  token_ttl=1h \
  token_max_ttl=24h \
  secret_id_ttl=0 \
  secret_id_num_uses=0

vault write auth/approle/role/dogear-backup \
  token_policies=dogear-backup \
  token_ttl=15m \
  token_max_ttl=1h \
  secret_id_ttl=0 \
  secret_id_num_uses=0

echo "AppRoles ready: 'dogear' with policy 'dogear-app', 'dogear-backup' with policy 'dogear-backup'"
