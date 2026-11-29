#!/usr/bin/env bash
#
# Create a compressed PostgreSQL backup for the production stack.
# Run from anywhere; the script changes into its own directory (the compose
# project directory on the server).
#
#   ./backup.sh [prefix]
#
# Environment:
#   BACKUP_DIR      destination directory (default: $HOME/ems-backups)
#   RETENTION_DAYS  delete backups older than this many days (default: 14)
#
set -euo pipefail

cd "$(dirname "$0")"

PREFIX="${1:-scheduled}"
BACKUP_DIR="${BACKUP_DIR:-$HOME/ems-backups}"
RETENTION_DAYS="${RETENTION_DAYS:-14}"
TIMESTAMP="$(date -u +%Y%m%d-%H%M%S)"
TARGET="$BACKUP_DIR/${PREFIX}-${TIMESTAMP}.sql.gz"
TEMP="$TARGET.partial"

mkdir -p "$BACKUP_DIR"
trap 'rm -f "$TEMP"' EXIT

echo "Creating $TARGET"

# pg_dump runs inside the postgres container so the client version always
# matches the server. --clean makes the dump directly restorable.
docker compose exec -T postgres sh -c \
  'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" --clean --if-exists --no-owner' \
  | gzip -9 > "$TEMP"

test -s "$TEMP"
gzip -t "$TEMP"
mv "$TEMP" "$TARGET"
trap - EXIT

# Keep disk usage bounded. Only this prefix is pruned.
find "$BACKUP_DIR" -maxdepth 1 -name "${PREFIX}-*.sql.gz" -mtime +"$RETENTION_DAYS" -delete

echo "Backup complete: $TARGET"
