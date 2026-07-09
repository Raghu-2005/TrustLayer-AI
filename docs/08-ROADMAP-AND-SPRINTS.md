# Development Roadmap & Sprint Plan

This maps directly to how I (the assistant) will deliver code across subsequent
responses — each numbered item below is one delivery unit, fully real, no stubs.

## Phase 0 — Foundation (this response)
- SRS, HLD, LLD, DB schema/ER, security model, event model, API contracts, deployment
  architecture, monorepo skeleton, this roadmap.

## Phase 1 — Identity & Edge (real, deployable)
1. `apps/backend/auth-service` — full registration/login/MFA/OAuth/refresh-rotation, Flyway migrations, unit + Testcontainers integration tests, Dockerfile.
2. `apps/backend/api-gateway` — Spring Cloud Gateway, JWT validation via JWKS, rate limiting, routing table for all downstream services (routes added incrementally as services land).
3. `apps/backend/user-service` — profile CRUD, preferences.
4. `infrastructure/docker/docker-compose.yml` — brings up Postgres, Redis, Kafka, OpenSearch + the three services above, runnable end-to-end.
5. `.github/workflows/` — CI for the above (lint, test, build, scan).
6. `apps/frontend` skeleton — Vite + React + TS + Tailwind + Shadcn, auth pages (register/login/MFA) wired to real Auth Service.

## Phase 2 — Verification Core (the product's actual value)
7. ✅ `apps/backend/ai-service` — provider abstraction with real OpenAI + Anthropic adapters wired to real API calls, `ProviderRouter` with automatic fallback, versioned prompt templates with prompt-injection guardrails.
8. ⬜ `apps/backend/evidence-service` — real integrations with Wikipedia, PubMed, Semantic Scholar, CrossRef, arXiv (all have free public APIs, no key required for most), Redis caching, source ranking. **Next up.**
9. ⬜ `apps/backend/search-service` — OpenSearch hybrid BM25+vector search over the evidence corpus.
10. ✅ `apps/backend/verification-service` — full orchestration pipeline, `TrustScoreCalculator` (pure, exhaustively unit tested — see its own README for the bug this testing process caught and fixed), SSE streaming endpoint via Redis pub/sub.
11. ⬜ Frontend: Verification Dashboard (submit response, live progressive results, per-claim breakdown, citations).

Until evidence-service exists, verification-service's evidence-retrieval calls fail closed (connection refused) and the orchestrator degrades the affected claim to `UNVERIFIABLE` rather than failing the whole request — real, intentional graceful degradation, not a hidden gap.

## Phase 3 — Organization, Billing, Observability, Scale-out
12. `organization-service`, `billing-service` (Stripe), `notification-service`, `analytics-service`, `report-service` (PDF/CSV/JSON export), `admin-service`, `audit-service`.
13. Observability stack: OTel instrumentation in every service, Prometheus + Grafana dashboards, alerting rules.
14. Kubernetes manifests (or Helm charts) per service, HPAs, PDBs, Ingress, cert-manager.
15. Hardened CI/CD: staging auto-deploy on PR, production deploy on tag, smoke tests, rollback.
16. Full documentation pass: ADRs finalized, contribution guide, onboarding guide, threat model refresh, cost estimation with real numbers.

## Definition of Done (every item above)

- Compiles/builds and runs via `docker-compose up` (or the relevant `npm`/`gradle` command) with zero manual patching.
- Has real business logic — no `// TODO`, no `return mockData`, no hardcoded fake responses where real logic was asked for.
- Has unit tests (domain/service layer) and, for anything touching a datastore or external boundary, an integration test (Testcontainers).
- Has its Dockerfile and is wired into `docker-compose.yml`.
- Has its own CI workflow file.
- Documented in its own `README.md` inside the service folder (run instructions, env vars required).

## Next Response

I'll build **evidence-service**: real integrations with Wikipedia, PubMed,
Semantic Scholar, CrossRef, and arXiv (free public APIs), Redis caching,
source credibility ranking, and the internal `/internal/v1/evidence/search`
endpoint that verification-service's `EvidenceServiceClient` already calls.
Once that's in, the full pipeline runs end-to-end for real. Say "go" (or
tell me to reorder/adjust) and I'll begin.
