#!/usr/bin/env bash
set -euo pipefail

API_URL="${API_URL:-http://localhost:8080}"
ADMIN_EMAIL="${ADMIN_EMAIL:-admin@dogear.local}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-shelf-lantern-quietly-47}"

token=$(curl -sf -X POST "$API_URL/api/v1/auth/login" -H 'Content-Type: application/json' \
  -d "{\"email\":\"$ADMIN_EMAIL\",\"password\":\"$ADMIN_PASSWORD\"}" | jq -r .accessToken)

curl -sf -X POST -H "Authorization: Bearer $token" "$API_URL/api/v1/admin/catalog-import" > /dev/null

for _ in $(seq 1 60); do
  found=$(curl -sf "$API_URL/api/v1/books/search?q=dune" | jq '[.content[] | select(.source == "dogear")] | length' || true)
  if [ "${found:-0}" -gt 0 ]; then
    echo "Catalog ready: $found catalog books match \"dune\""
    exit 0
  fi
  sleep 5
done

echo "The catalog import did not finish in 5 minutes" >&2
exit 1
