# Deployment

Production runs on a single AWS EC2 instance with Docker Compose:

```
Internet :80 / :443
        │
        ▼
   ems-caddy (Caddy, automatic HTTPS)
        ├── ems.saibende.in      ──▶ ems-frontend (nginx) ──/api──▶ ems-backend
        └── api-ems.saibende.in  ─────────────────────────────────▶ ems-backend
                                                                          │
                                                                          ▼
                                                                  ems-postgres
```

- Pull requests and pushes run backend tests plus a frontend type-check/build.
- On `main`, frontend and backend images are built and pushed to GitHub Container
  Registry (GHCR).
- The deploy job connects to EC2 over SSH, takes a pre-deploy PostgreSQL backup,
  refreshes `~/ems/.env`, pulls the new images, and recreates the containers.
- PostgreSQL data lives in the named Docker volume `ems_postgres_data` and is
  never touched by deploys.
- Caddy terminates TLS on ports 80/443 and obtains free Let's Encrypt
  certificates for `ems.saibende.in` and `api-ems.saibende.in`. Certificates
  live in the `ems_caddy_data` volume and renew automatically.

## Pipeline

`.github/workflows/deploy.yml`:

1. **test** – runs `./mvnw test` (rate limiting, cookie flags, JWT/token-version,
   client-IP, and password-generator tests) and `npm run build`.
2. **build** – builds `backend/Dockerfile` and `frontend/Dockerfile`, pushes
   `:latest` and `:<git-sha>` tags to GHCR. Pull requests only build; they do not
   push or deploy.
3. **deploy** (main only) – uploads `deploy/docker-compose.yml`,
   `deploy/Caddyfile`, `deploy/backup.sh`, and `deploy/recover-admin.sh`, writes
   `~/ems/.env`, runs `deploy/backup.sh predeploy`, logs in to GHCR with the
   short-lived `GITHUB_TOKEN`, runs `docker compose pull` and
   `docker compose up -d --wait`, reloads Caddy, then verifies HTTPS health,
   HSTS, CSP, and the CSRF endpoint.

Runs for the same ref are queued (not cancelled) so a deploy is never
interrupted halfway; PR runs can be cancelled by newer commits.

See [security.md](security.md) for the session model, rate limits, audit log,
backup/restore, and account-recovery runbooks.

## Required GitHub repository secrets

| Secret | Purpose |
| --- | --- |
| `EC2_HOST` | Public hostname/IP of the instance |
| `EC2_USER` | SSH user (`ubuntu`) |
| `EC2_SSH_KEY` | Private key contents (`.pem`) |
| `POSTGRES_PASSWORD` | Database password used by Postgres and the backend |
| `JWT_SECRET` | JWT signing key (32+ random bytes) |

The backend also accepts optional security tuning variables (rate limits, CSRF
cookie `Secure`, API docs) documented in [security.md](security.md). Production
sets `CSRF_COOKIE_SECURE=true` and leaves API docs disabled by default.

The repository's **Settings → Actions → General → Workflow permissions** must
allow read and write (the build job needs `packages: write`).

## AWS setup checklist

- EC2 instance with Docker + Docker Compose installed; `ubuntu` user in the
  `docker` group.
- Security group inbound rules: `22` from your IP, `80` and `443` from
  `0.0.0.0/0`.
- Attach an **Elastic IP**; otherwise the public IP changes on stop/start and
  `EC2_HOST` and DNS must be updated.
- 2 GB RAM is enough for this stack (backend heap is capped at 512 MB); a 1 GB
  swap file is recommended as insurance.

## DNS and HTTPS

DNS for `saibende.in` is hosted at Vercel. Two A records point at the EC2
Elastic IP:

| Type | Name | Value |
| --- | --- | --- |
| A | `ems` | Elastic IP |
| A | `api-ems` | Elastic IP |

The apex and `www` records are unaffected.

The bare Elastic IP (`http://15.252.190.98`) redirects to
`https://ems.saibende.in`, so old bookmarks still work. If the Elastic IP ever
changes, update that block in `deploy/Caddyfile`.

Caddy obtains and renews certificates automatically once DNS resolves and ports
80/443 are reachable. No manual certificate steps are required. To force a new
certificate (for example after changing a hostname), remove the `ems_caddy_data`
volume:

```bash
cd ~/ems
docker compose down
docker volume rm ems_caddy_data
docker compose up -d --wait
```

Note: Let's Encrypt rate-limits duplicate certificates, so do this sparingly.

## Operations

```bash
cd ~/ems

docker compose ps                 # status + health
docker compose logs -f caddy      # TLS / reverse proxy logs
docker compose logs -f backend    # backend logs
docker compose logs -f frontend   # nginx logs
docker compose restart backend    # restart one service
docker compose down               # stop (keeps DB and certificate volumes)
```

### Manual redeploy

GitHub → Actions → **Deploy to AWS EC2** → **Run workflow**, or push any commit
to `main`.

### Rollback

Every image is also tagged with its commit SHA. On the server:

```bash
cd ~/ems
sed -i 's/^IMAGE_TAG=.*/IMAGE_TAG=<previous-sha>/' .env
docker compose pull && docker compose up -d --wait
```

To find previous SHAs: `git log --oneline` locally, or the Actions run list.

### Database backup / restore

Every deploy creates a `predeploy-*` dump automatically. For scheduled backups
and restore steps, see [security.md](security.md#backups). The short version:

```bash
cd ~/ems
./backup.sh scheduled
gunzip -c ~/ems-backups/scheduled-YYYYMMDD-HHMMSS.sql.gz \
  | docker compose exec -T postgres sh -c 'psql -U "$POSTGRES_USER" -d "$POSTGRES_DB"'
```

Keep off-instance copies; a dump on the same EC2 disk does not survive a lost
volume or instance.

### Account recovery

- Platform admins can reset a company admin password from **Companies**.
- Company admins can reset employee passwords from **All Employees**.
- Maintain at least two super admins at **Platform Admins**.
- For a total lockout, run `~/ems/recover-admin.sh` (see
  [security.md](security.md#account-recovery)).

### First platform owner and companies

A fresh database has no accounts.

1. Open `https://ems.saibende.in/setup` and create the platform `SUPER_ADMIN`.
   Setup can only be completed once.
2. Sign in at `https://ems.saibende.in/platform/login` to reach the platform console.
3. Companies can self-signup at `https://ems.saibende.in/signup`, or the platform
   owner can create one at `/platform/companies` with a temporary admin password.
4. Company admins sign in at `/admin/login`; managers and employees use
   `/manager/login` and `/employee/login`.

### Upgrading from the single-company schema

The multi-company release is not backwards compatible with the old single-company
accounts. Back up first, then start from a clean database:

```bash
cd ~/ems

# 1. Back up the old database
docker exec ems-postgres pg_dump -U admin -d leave_management > ~/leave_management-pre-multicompany.sql

# 2. Stop the stack and remove the database volume (destructive)
docker compose down
docker volume rm ems_postgres_data

# 3. Deploy the new images and start clean
docker compose up -d --wait
```

Then complete `/setup` and create companies. Keep the SQL backup until the new
platform has been verified.

## Endpoints

| URL | Purpose |
| --- | --- |
| `https://ems.saibende.in` | Web app |
| `https://ems.saibende.in/api/health` | Health check |
| `https://api-ems.saibende.in/api/health` | API health check |

Swagger/OpenAPI is disabled in production and is not proxied by Caddy. Enable it
only locally with `API_DOCS_ENABLED=true`.

## Notes

- `application.properties` still contains local-dev defaults; production values
  are supplied entirely through environment variables in `deploy/docker-compose.yml`.
- `spring.jpa.hibernate.ddl-auto=update` creates the schema on first boot. There
  is no migration tool yet, so schema changes should stay backward compatible.
- TLS is terminated by the `caddy` service. Port 80 is only used for ACME
  challenges and HTTP→HTTPS redirects.
