# Auth Service

Registration, email verification, login, MFA (TOTP), OAuth2 (Google/GitHub/Microsoft),
and JWT access/refresh token lifecycle (rotation + reuse detection).

## Run locally (standalone, without the rest of the platform)

Requires a Postgres instance reachable at the configured `DB_HOST`/`DB_PORT`.

```bash
export DB_HOST=localhost DB_PORT=5432 DB_NAME=atvp_auth DB_USER=atvp DB_PASSWORD=atvp
export MFA_ENCRYPTION_KEY_BASE64=$(openssl rand -base64 32)
./gradlew :apps:backend:auth-service:bootRun
```

Normally you'll instead run the whole stack via
`infrastructure/docker/docker-compose.yml` (see repo root README), which wires
Postgres/Redis and the other Phase 1 services automatically.

## Environment variables

| Variable | Purpose | Required in prod |
|---|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Postgres connection | yes |
| `REDIS_HOST`, `REDIS_PORT` | Redis connection | yes |
| `JWT_PRIVATE_KEY_PEM`, `JWT_PUBLIC_KEY_PEM` | RSA key pair for signing access tokens. If unset, an ephemeral key pair is generated at startup — fine for local dev, **never for production** (tokens become invalid on every restart and multiple replicas would disagree on signatures) | yes |
| `MFA_ENCRYPTION_KEY_BASE64` | 32-byte base64 AES-256 key for encrypting TOTP secrets at rest | yes |
| `GOOGLE_CLIENT_ID` / `_SECRET`, `GITHUB_CLIENT_ID` / `_SECRET`, `MICROSOFT_CLIENT_ID` / `_SECRET` | OAuth2 app credentials. Safe to leave unset in dev — the service still starts, those login buttons will just fail | no (per-provider) |
| `SMTP_HOST`, `SMTP_PORT`, `SMTP_USER`, `SMTP_PASSWORD` | Outbound email for verification/reset links | yes |
| `PUBLIC_BASE_URL`, `FRONTEND_BASE_URL`, `CORS_ALLOWED_ORIGINS` | Link generation + CORS | yes |

## Generating a production RSA key pair

```bash
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out private.pem
openssl rsa -pubout -in private.pem -out public.pem
```
Store both in your secrets manager, not in `.env` files committed to git.

## Tests

```bash
./gradlew :apps:backend:auth-service:test
```

Includes pure domain unit tests (no Spring context) and a full-lifecycle
integration test against a real Postgres via Testcontainers
(register → verify → login → refresh → reuse-detection).
