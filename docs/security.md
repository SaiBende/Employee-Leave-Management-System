# Security Hardening (Phase 2)

This document describes the security controls added after the multi-company
launch, plus the recovery and backup procedures operators need.

## Browser sessions

- Login, setup, and password change now issue an **httpOnly** cookie named
  `ems_session`. JavaScript cannot read it.
- The cookie is `SameSite=Lax`, `Path=/`, and `Secure` whenever the request
  arrived over HTTPS (including behind Caddy's `X-Forwarded-Proto`).
- The JWT lifetime still comes from `JWT_EXPIRATION` (24 hours by default).
- The frontend reads the signed-in user from `GET /api/auth/me`; it no longer
  stores a token or user object in `localStorage`. Credentials left by older
  releases are deleted on load.
- `/api/auth/login` still returns a Bearer token for automation and backwards
  compatibility. Browsers ignore it. Bearer requests are exempt from CSRF
  because browsers never attach that header automatically.

### CSRF

- Double-submit cookie: `XSRF-TOKEN` (readable by JavaScript) and the
  `X-XSRF-TOKEN` header.
- The frontend fetches a token from `GET /api/auth/csrf` before its first
  state-changing request and retries once if a token goes stale.
- The CSRF cookie is marked `Secure` in production through
  `CSRF_COOKIE_SECURE=true` in `deploy/docker-compose.yml`.
- Bearer-token requests are exempt. So are `POST /api/auth/login`, `/setup`,
  and `/signup-company`, which are anonymous and only accept
  `application/json`; that keeps one-request Bearer login working for API
  clients, while browsers cannot send a cross-site JSON request without a
  CORS preflight (CORS is disabled). All authenticated state-changing
  endpoints still require the token.

### Session revocation

`employees.token_version` is embedded in each JWT. The filter compares it on
every request. The version is incremented when:

- a user changes their own password;
- an admin issues a temporary password;
- an admin changes an employee's email or role;
- the break-glass script resets a password.

Old tokens stop working immediately, including tokens for other devices.
Company suspension and deletion are still checked against the database on every
request.

## Authentication rate limits

Limits are in-memory sliding windows (single backend instance).

| Scope | Default | Property / env |
| --- | --- | --- |
| Login attempts per client IP | 30 / 5 min | `LOGIN_IP_LIMIT`, `LOGIN_IP_WINDOW_SECONDS` |
| Failed logins per account | 5 / 15 min | `LOGIN_ACCOUNT_LIMIT`, `LOGIN_ACCOUNT_WINDOW_SECONDS` |
| Company signups per IP | 5 / hour | `SIGNUP_IP_LIMIT`, `SIGNUP_IP_WINDOW_SECONDS` |
| Platform setup attempts per IP | 5 / hour | `SETUP_IP_LIMIT`, `SETUP_IP_WINDOW_SECONDS` |
| Failed current-password checks | 10 / 15 min | `PASSWORD_ACCOUNT_LIMIT`, `PASSWORD_ACCOUNT_WINDOW_SECONDS` |

Exceeded limits return HTTP `429` with `Retry-After`. Counters reset when the
backend restarts. If the backend is ever scaled to multiple instances, move
these counters to Redis (or another shared store).

Client IPs are resolved from Caddy's `X-Real-IP`, with `X-Forwarded-For` as a
fallback. Caddy overwrites `X-Real-IP` at the edge, so clients cannot spoof it.

## Audit log

Security-relevant events are written to the `audit_logs` table and shown in the
UI:

- Platform: **Audit Log** page, across all companies.
- Company admin: **Audit Log** page, scoped to their company.

Recorded events include successful and failed logins, blocked logins, portal
mismatches, logout, password changes/resets, company creation/signup/suspension,
super-admin creation, employee create/update/delete, and department
create/delete. Entries store the actor, company, target, IP, user agent, and
timestamp. Passwords and tokens are never written to the audit log.

Audit writes are best-effort: a logging failure never blocks the operation.
Company admins only see entries carrying their `company_id`; failed logins for
unknown accounts are visible to platform admins.

## Backups

`deploy/backup.sh` creates a gzip-compressed, `--clean` PostgreSQL dump in
`$HOME/ems-backups` and prunes files older than 14 days.

- **Every production deploy runs a `predeploy-*` backup before pulling new
  images.** If the backup fails, the deploy stops.
- Install a nightly cron job on the server:

```bash
chmod +x ~/ems/backup.sh
crontab -e
# 02:15 UTC every day
15 2 * * * cd /home/ubuntu/ems && BACKUP_DIR=/home/ubuntu/ems-backups ./backup.sh scheduled >> /home/ubuntu/ems-backups/backup.log 2>&1
```

- Verify a backup is readable before relying on it:
  `gzip -t ~/ems-backups/scheduled-*.sql.gz`.
- Copy backups off the instance (S3 or another host). A backup on the same disk
  does not survive a lost volume.
- Restore into the running database:

```bash
cd ~/ems
gunzip -c ~/ems-backups/predeploy-YYYYMMDD-HHMMSS.sql.gz \
  | docker compose exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
```

Stop the backend first for a clean restore, then start it again:

```bash
docker compose stop backend
# restore...
docker compose start backend
```

Test a restore on a scratch database before an emergency, not during one.

## Account recovery

| Situation | Recovery path |
| --- | --- |
| Employee forgot password | Company admin → **All Employees** → **Reset**; share the temporary password |
| Company admin locked out | Platform admin → **Companies** → **Reset password** |
| Super admin locked out | Another super admin can reset via the database only today; use the break-glass script |
| Primary super admin unavailable | Use a second super admin created at **Platform Admins** |
| No super admin exists at all | The public `/setup` page is available and rate-limited |

### Break-glass script

`deploy/recover-admin.sh` resets any existing account directly in PostgreSQL.
It generates a bcrypt hash with Docker, updates the password, sets
`must_change_password`, and bumps `token_version` so old sessions die.

```bash
cd ~/ems
chmod +x recover-admin.sh
./recover-admin.sh
```

Run it from the compose directory on the server. If the account does not exist
the update affects zero rows; create users through the normal UI instead.

### Super admin redundancy

Create at least two super admin accounts at **Platform Admins** and store their
credentials separately. A single super admin is a single point of failure.

## API documentation

Swagger/OpenAPI is **disabled by default**. Enable it only on a local machine:

```bash
API_DOCS_ENABLED=true ./mvnw spring-boot:run
```

Production does not proxy `/swagger-ui` or `/v3/api-docs`.

## Security headers

Caddy and nginx send HSTS, `X-Content-Type-Options`, `X-Frame-Options: DENY`,
`Referrer-Policy`, `Permissions-Policy`, `Cross-Origin-Opener-Policy`, and a
strict Content Security Policy. Caddy removes the `Server` header. The CSP
allows only same-origin scripts, same-origin/local fonts and images, and inline
styles (needed by the React styling layer).

## CI and deployment safeguards

- Pull requests and pushes run backend unit tests and a frontend type-check +
  production build. The build job does not push images for PRs.
- Production deploys only run on `main` (or manual dispatch).
- Each deploy: upload compose/proxy scripts → write `.env` → **pre-deploy
  database backup** → pull images → wait for health → reload Caddy → verify
  HTTPS, HSTS, CSP, health, and the CSRF endpoint.
- `spring.jpa.hibernate.ddl-auto=update` remains in place. There is still no
  migration tool; schema changes must stay backward compatible and be backed up
  before deployment.

## Staging

A live staging environment is still pending a DNS/cost decision. When added:

- Use a separate compose project name, separate volumes, and a separate
  database; never point staging at the production volume.
- Use a separate `JWT_SECRET` and `POSTGRES_PASSWORD`.
- Keep staging out of the production deploy job, or add an explicit approval
  gate. It must not receive real employee data.
