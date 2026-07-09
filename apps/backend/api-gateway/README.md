# API Gateway

Single entry point for all client traffic. Validates JWTs issued by the Auth
Service (via its published JWKS — no shared secret), applies Redis-backed
rate limiting per API key/user/IP, and routes to downstream services.

## Run locally

```bash
export REDIS_HOST=localhost REDIS_PORT=6379
export AUTH_SERVICE_URI=http://localhost:8081
export AUTH_JWKS_URI=http://localhost:8081/api/v1/auth/.well-known/jwks.json
./gradlew :apps:backend:api-gateway:bootRun
```

## Adding a new route

Add an entry under `spring.cloud.gateway.routes` in `application.yml` — see
the `user-service` route for the pattern (path predicate + rate limiter
filter). Each new backend service added in later phases (verification,
evidence, ai, ...) gets one entry here.
