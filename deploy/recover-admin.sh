#!/usr/bin/env bash
#
# Break-glass recovery: reset a user's password directly in PostgreSQL.
# Intended for a locked-out super admin when the normal UI is unavailable.
#
# Run from the compose project directory on the server:
#
#   ./recover-admin.sh
#
# Requires Docker (used to generate a bcrypt hash) and the running postgres
# container. The account must already exist; if no super admin exists at all,
# the public /setup page is available instead.
#
set -euo pipefail

cd "$(dirname "$0")"

read -r -p "Account email: " EMAIL
read -r -s -p "New temporary password (min 8 chars): " PASSWORD
echo
read -r -s -p "Confirm password: " CONFIRM
echo

if [[ -z "$EMAIL" || ${#PASSWORD} -lt 8 || "$PASSWORD" != "$CONFIRM" ]]; then
  echo "Aborted: email is required and passwords must match (8+ characters)." >&2
  exit 1
fi

if [[ ! "$EMAIL" =~ ^[^[:space:]@]+@[^[:space:]@]+\.[^[:space:]@]+$ ]]; then
  echo "Aborted: enter a valid email address." >&2
  exit 1
fi

# bcrypt hash with cost 10, compatible with Spring Security's BCryptPasswordEncoder.
HASH="$(docker run --rm httpd:2.4-alpine htpasswd -nbBC 10 user "$PASSWORD" | cut -d: -f2)"
unset PASSWORD CONFIRM

if [[ -z "$HASH" ]]; then
  echo "Aborted: could not generate a password hash." >&2
  exit 1
fi

# Double single quotes so the value is safe inside a SQL literal.
EMAIL_SQL="${EMAIL//\'/\'\'}"

printf '%s\n' \
  "UPDATE employees" \
  "   SET password = '$HASH'," \
  "       must_change_password = true," \
  "       token_version = COALESCE(token_version, 0) + 1," \
  "       updated_at = now()" \
  " WHERE lower(email) = lower('$EMAIL_SQL');" \
  | docker compose exec -T postgres sh -c \
      'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1'

echo "Password updated (if the account exists). Existing sessions were invalidated."
echo "The user must change the temporary password after signing in."
