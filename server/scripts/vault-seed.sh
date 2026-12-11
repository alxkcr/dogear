#!/bin/sh
set -eu

keys=/run/dogear
if [ ! -s "$keys/dogear.jwt.private-key" ]; then
  openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:3072 -out "$keys/dogear.jwt.private-key" 2>/dev/null
  openssl pkey -in "$keys/dogear.jwt.private-key" -pubout -out "$keys/dogear.jwt.public-key"
fi
chmod 0400 "$keys"/dogear.jwt.*

vault kv put secret/dogear/app \
  spring.datasource.username=dogear \
  spring.datasource.password=dogear \
  spring.data.redis.password=dogear-local-redis \
  dogear.covers.storage.access-key=dogear \
  dogear.covers.storage.secret-key=dogear-local-secret \
  dogear.jwt.private-key=@"$keys/dogear.jwt.private-key" \
  dogear.jwt.public-key=@"$keys/dogear.jwt.public-key" \
  dogear.admin.password=shelf-lantern-quietly-47

echo "Seeded secret/dogear/app in Vault at $VAULT_ADDR"
