#!/usr/bin/env bash
set -euo pipefail

API_URL="${API_URL:-http://localhost:8080}"
ADMIN_EMAIL="${ADMIN_EMAIL:-admin@dogear.local}"
ADMIN_PASSWORD="${ADMIN_PASSWORD:-shelf-lantern-quietly-47}"
MAILPIT_URL="${MAILPIT_URL:-http://localhost:8025}"
REVIEWER_EMAIL="${REVIEWER_EMAIL:-reviewer@dogear.local}"
REVIEWER_PASSWORD="${REVIEWER_PASSWORD:-margin-notes-kindly-83}"

log_in() {
  curl -sf -X POST "$API_URL/api/v1/auth/login" -H 'Content-Type: application/json' \
    -d "{\"email\":\"$1\",\"password\":\"$2\"}" | jq -r .accessToken
}

verification_token() {
  local id
  id=$(curl -sf -G "$MAILPIT_URL/api/v1/search" --data-urlencode "query=to:$REVIEWER_EMAIL" | jq -r '.messages[0].ID // empty')
  [ -n "$id" ] || return 1
  curl -sf "$MAILPIT_URL/api/v1/message/$id" | jq -r .Text | grep -o 'token=[A-Za-z0-9._~%-]*' | head -n 1
}

seed_reviewer() {
  local book_id="$1" access verified token
  curl -s -o /dev/null -X POST "$API_URL/api/v1/auth/register" -H 'Content-Type: application/json' \
    -d "{\"displayName\":\"Ada\",\"email\":\"$REVIEWER_EMAIL\",\"password\":\"$REVIEWER_PASSWORD\"}"
  access=$(log_in "$REVIEWER_EMAIL" "$REVIEWER_PASSWORD")
  verified=$(curl -sf -H "Authorization: Bearer $access" "$API_URL/api/v1/me" | jq -r .emailVerified)
  if [ "$verified" != "true" ]; then
    for _ in $(seq 1 30); do
      token=$(verification_token) && break
      sleep 2
    done
    if [ -z "${token:-}" ]; then
      echo "No verification email for $REVIEWER_EMAIL reached Mailpit at $MAILPIT_URL" >&2
      exit 1
    fi
    curl -sf -X POST "$API_URL/api/v1/auth/verify-email" -H 'Content-Type: application/json' \
      -d "{\"token\":\"${token#token=}\"}" > /dev/null
  fi
  curl -s -o /dev/null -X POST -H "Authorization: Bearer $access" -H 'Content-Type: application/json' \
    -d "{\"bookId\":\"$book_id\",\"status\":\"READ\"}" "$API_URL/api/v1/me/shelf"
  curl -s -o /dev/null -X PATCH -H "Authorization: Bearer $access" -H 'Content-Type: application/json' \
    -d '{"status":"READ"}' "$API_URL/api/v1/me/shelf/$book_id"
  curl -sf -H "Authorization: Bearer $access" "$API_URL/api/v1/me/shelf/$book_id" | jq -e '.status == "READ"' > /dev/null
  curl -s -o /dev/null -X DELETE -H "Authorization: Bearer $access" "$API_URL/api/v1/me/reviews/$book_id"
  echo "Reviewer ready: $REVIEWER_EMAIL has a confirmed email, has read \"Dune\" and has not reviewed it"
}

token=$(log_in "$ADMIN_EMAIL" "$ADMIN_PASSWORD")

curl -sf -X POST -H "Authorization: Bearer $token" "$API_URL/api/v1/admin/catalog-import" > /dev/null

for _ in $(seq 1 60); do
  catalog=$(curl -sf "$API_URL/api/v1/books/search?q=dune" | jq -c '[.content[] | select(.source == "dogear")]' || true)
  found=$(jq 'length' <<< "${catalog:-[]}")
  if [ "$found" -gt 0 ]; then
    echo "Catalog ready: $found catalog books match \"dune\""
    seed_reviewer "$(jq -r '[.[] | select(.title == "Dune")][0].id // .[0].id' <<< "$catalog")"
    exit 0
  fi
  sleep 5
done

echo "The catalog import did not finish in 5 minutes" >&2
exit 1
