#!/bin/sh
set -eu

at="${BACKUP_TIME:-03:00}"
trap 'exit 0' TERM INT

while :; do
  now="$(date -u +%s)"
  next="$(date -u -d "$(date -u +%Y-%m-%d) $at:00" +%s)"
  if [ "$next" -le "$now" ]; then
    next=$((next + 86400))
  fi
  echo "$(date -u +%Y-%m-%dT%H:%M:%SZ) Next backup at $(date -u -d "@$next" +%Y-%m-%dT%H:%M:%SZ)"
  sleep $((next - now)) &
  wait $!
  backup || echo "$(date -u +%Y-%m-%dT%H:%M:%SZ) Backup failed" >&2
done
