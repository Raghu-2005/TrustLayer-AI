# User Service

Owns profile data (display name, timezone, locale, dark-mode preference).
Deliberately excludes anything credential-related — that's the Auth
Service's job (see HLD.md service responsibility matrix).

Trusts the same JWTs the Gateway already validated, re-validating them
independently against auth-service's JWKS (defense in depth).

## Run locally

```bash
export DB_HOST=localhost DB_PORT=5432 DB_NAME=atvp_user DB_USER=atvp DB_PASSWORD=atvp
export AUTH_JWKS_URI=http://localhost:8081/api/v1/auth/.well-known/jwks.json
./gradlew :apps:backend:user-service:bootRun
```

## Tests

```bash
./gradlew :apps:backend:user-service:test
```
