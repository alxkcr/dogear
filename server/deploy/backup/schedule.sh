#!/bin/sh
set -eu

at="${BACKUP_TIME:-03:00}"
case "$at" in
  [01][0-9]:[0-5][0-9] | 2[0-3]:[0-5][0-9]) ;;
  *) echo "BACKUP_TIME must be HH:MM in UTC" >&2; exit 1 ;;
esac

log() {
  jq -cn --arg level "$1" --arg message "$2" '{timestamp: (now | todate), level: $level, logger: "schedule", message: $message}'
}

trap 'exit 0' TERM INT

while :; do
  now="$(date -u +%s)"
  next="$(date -u -d "$(date -u +%Y-%m-%d) $at:00" +%s)"
  if [ "$next" -le "$now" ]; then
    next=$((next + 86400))
  fi
  log INFO "Next backup at $(date -u -d "@$next" +%Y-%m-%dT%H:%M:%SZ)"
  sleep $((next - now)) &
  wait $!
  backup || log ERROR "Backup failed"
done
