# Changelog

All notable changes to this project are documented here. Format loosely
follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).

## [Unreleased]

### Phase 2 — Verification Core (in progress: 2 of 4 services complete)

**Added**
- `apps/backend/verification-service`: full orchestration pipeline (claim extraction -> per-claim evidence retrieval -> AI stance judging -> deterministic scoring), the `TrustScoreCalculator` implementing the HLD.md §7 formula exactly (pure function, zero framework dependencies), SSE streaming of per-claim results via Redis pub/sub (works correctly across multiple replicas), async pipeline execution via a dedicated thread pool, Resilience4j circuit breakers + retry around calls to ai-service/evidence-service, Flyway schema, and an exhaustive table-driven test suite for the scoring algorithm plus the request state machine.
- `apps/backend/ai-service`: real, working OpenAI and Anthropic adapters (direct REST calls, no SDK), `ProviderRouter` with automatic fallback across providers, versioned prompt templates with explicit prompt-injection guardrails (user-supplied text is always treated as data, never instructions), defensive JSON response parsing, internal-only shared-secret auth (never routed through the Gateway).
- Both services wired into `docker-compose.yml`, given their own CI workflows, and routed (verification-service only — ai-service stays internal-only) through the API Gateway.

**Not yet built (tracked for the next session)**
- `evidence-service` — real integrations with Wikipedia/PubMed/Semantic Scholar/CrossRef/arXiv. Until this exists, verification-service's evidence retrieval calls will fail closed (connection refused), which the orchestrator handles gracefully by marking affected claims `UNVERIFIABLE` rather than failing the request — this is honest degradation, not a hidden gap.
- `search-service` — OpenSearch-backed hybrid BM25+vector caching layer in front of evidence-service.

**Bugs caught and fixed during development** (via standalone `javac`-compiled smoke tests against the pure domain logic, run before the JUnit suite was even written):
- `TrustScoreCalculator`'s support-normalization originally let a single low-credibility source with nothing contradicting it score almost as high as several strong corroborating sources, because it normalized by ratio only, not magnitude. Fixed to scale against the claim's expected source count.
- `ProviderRouter` originally implemented the same `AiProviderPort` interface it also collected via `List<AiProviderPort>` injection — a circular self-reference. Fixed by making it a plain orchestrating service instead.
- `ai-service`'s internal auth filter was going to be registered both automatically (as a `@Component`) and manually via `FilterRegistrationBean`, which would have run it twice per request. Fixed by removing the redundant manual registration.
- `SubmitVerificationHandler` originally invoked the async orchestrator directly inside the same `@Transactional` method that persisted the request — a race where the worker thread could start before the insert was visible on its own DB connection. Fixed with an after-commit `ApplicationEvent` instead.

### Phase 1 — Identity & Edge (complete)

**Added**
- `libs/common-kernel`: shared RFC 7807 problem-detail exception handling, correlation-ID filter.
- `apps/backend/auth-service`: registration, email verification, login with account lockout, TOTP-based MFA enrollment/verification, OAuth2 login (Google/GitHub/Microsoft) issuing platform JWTs, JWT access tokens (RS256) with a published JWKS endpoint, refresh-token rotation with reuse detection, forgot/reset password, Argon2id password hashing, AES-256-GCM MFA secret encryption, Flyway-managed schema, full domain unit tests + Testcontainers-based integration test covering the whole lifecycle.
- `apps/backend/api-gateway`: Spring Cloud Gateway routing to auth-service/user-service/verification-service, JWT validation via JWKS, Redis-backed per-key/user/IP rate limiting, security headers, CORS.
- `apps/backend/user-service`: profile CRUD (display name, timezone, locale, dark mode), lazy profile creation on first access, independent JWT validation (defense in depth).
- `apps/frontend`: React 18 + TypeScript + Vite + Tailwind SPA — login (with MFA challenge), registration, email verification, forgot/reset password, OAuth callback handling, protected dashboard wired to the real profile API. Redux Toolkit (in-memory tokens only) + React Query + React Hook Form/Zod. Verified to build, lint, and pass unit tests.
- `infrastructure/docker/docker-compose.yml`: full stack (Postgres with per-service databases, Redis, Mailpit for local email capture, all backend services, frontend).
- `.github/workflows/`: per-service CI (lint, unit+integration tests, Docker build, Trivy scan, push to GHCR on `main`) plus frontend CI (lint, test, build).
- Repo hygiene: Dependabot, CODEOWNERS, SECURITY.md, issue/PR templates, LICENSE.

### Phase 0 — Foundation (complete)
- SRS, HLD (with Mermaid architecture/sequence diagrams and the trust-score algorithm), LLD, ER diagram + database schema conventions, security/threat model, event model, OpenAPI contracts for Auth and Verification services, deployment architecture, ADRs, roadmap/sprint plan.

### Planned — Phase 3 (Org, Billing, Observability, Scale-out)
- `organization-service`, `billing-service`, `notification-service`, `analytics-service`, `report-service`, `admin-service`, `audit-service`; OpenTelemetry/Prometheus/Grafana; Kubernetes manifests; hardened CI/CD.
