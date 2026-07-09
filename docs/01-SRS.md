# Software Requirements Specification (SRS)
## AI Trust Verification Platform

Version: 0.1.0 (Phase 0 — Foundation)
Status: Draft for implementation

---

## 1. Purpose

The AI Trust Verification Platform (ATVP) is a middleware SaaS that ingests an AI-generated
response (from ChatGPT, Claude, Gemini, Llama, etc.), decomposes it into discrete factual
claims, verifies each claim against trusted external evidence sources, and returns a
structured **Verification Report** containing a trust score, per-claim confidence, citations,
and hallucination flags.

## 2. Scope (Phase 0 → Phase 3)

| Phase | Scope |
|---|---|
| Phase 0 | Architecture, contracts, schemas, repo skeleton (this document set) |
| Phase 1 | Auth Service + API Gateway + User Service — real, deployable, tested |
| Phase 2 | Verification Service + Evidence Service + AI Service (claim extraction, evidence retrieval, scoring) |
| Phase 3 | Organization/Billing/Notification/Analytics/Admin/Audit/Report services, observability stack, K8s manifests, CI/CD hardening |

Each phase produces a **fully working**, independently deployable increment. No phase ships
placeholder logic — a service is either not yet built, or it is real.

## 3. Actors

- **Anonymous Visitor** — can view marketing pages, pricing.
- **Registered User** — individual verifying responses, subject to plan quotas.
- **Organization Admin** — manages workspace, members, roles, billing.
- **Organization Member** — verifies responses under an org's quota/policy.
- **Platform Admin** — internal Anthropic-of-this-platform staff; full audit/moderation access.
- **API Consumer** — machine client using API keys / OAuth client-credentials.

## 4. Functional Requirements

### 4.1 Identity & Access (Phase 1)
- FR-1: Users register with email + password (Argon2id hashed) or OAuth (Google, GitHub, Microsoft).
- FR-2: Email verification required before first verification-request call.
- FR-3: JWT access tokens (15 min TTL) + rotating refresh tokens (7 day TTL, reuse-detection).
- FR-4: TOTP-based MFA, optional per-user, enforceable per-org policy.
- FR-5: Password reset via single-use, time-boxed signed token sent by email.
- FR-6: RBAC with roles: `PLATFORM_ADMIN`, `ORG_ADMIN`, `ORG_MEMBER`, `INDIVIDUAL`.
- FR-7: API keys (prefixed, hashed at rest, scoped, revocable, rate-limited independently).

### 4.2 Verification Pipeline (Phase 2)
- FR-8: Submit raw AI response text (+ optional source model metadata) for verification.
- FR-9: Pipeline extracts atomic factual claims (see AI Pipeline in HLD §5).
- FR-10: Each claim is classified (statistical, historical, scientific, legal, medical, product/doc, opinion-excluded).
- FR-11: System generates search queries per claim and retrieves evidence from configured trusted sources.
- FR-12: System computes per-claim confidence and an aggregate **Trust Score (0–100)** per the algorithm in HLD §7.
- FR-13: System flags likely hallucinations (claims with no supporting evidence or direct contradiction).
- FR-14: System returns a Verification Report: overall score, per-claim breakdown, citations, contradictions, explanation text.
- FR-15: Verification requests and reports are persisted and retrievable by ID (audit trail).
- FR-16: Streaming verification via WebSocket/SSE for long responses (claim-by-claim progressive results).

### 4.3 Organizations & Workspaces (Phase 3)
- FR-17: Org admins invite/remove members, assign roles, set claim-source policy (e.g., restrict to PubMed+gov for medical org).
- FR-18: Usage metering per user/org, enforced against subscription plan quota.
- FR-19: Subscription plans (Free, Pro, Team, Enterprise) with Stripe-based billing.

### 4.4 Reporting & Export (Phase 3)
- FR-20: Export verification reports as JSON, CSV, PDF.
- FR-21: Historical trust trend per user/org (dashboard analytics).

### 4.5 Admin & Audit (Phase 3)
- FR-22: Platform admin dashboard: user/org management, abuse review, system health.
- FR-23: Immutable audit log for auth events, verification requests, admin actions.

## 5. Non-Functional Requirements

| Category | Requirement |
|---|---|
| Availability | 99.9% for API Gateway + Auth; graceful degradation if an evidence source is down |
| Latency | p95 < 2.5s for single-claim verification (cache hit), < 8s cold (external evidence fetch) |
| Scalability | Horizontally scalable stateless services; verification workers autoscale on queue depth |
| Security | OWASP ASVS L2 baseline; see `05-SECURITY-MODEL.md` |
| Data retention | Verification reports retained per org policy, default 2 years, deletable on request (GDPR) |
| Observability | Every service exports Prometheus metrics + OpenTelemetry traces + structured JSON logs |
| Testability | ≥90% line coverage on domain/service layers; contract tests on every inter-service boundary |
| i18n | UI strings externalized; API responses locale-aware for error messages only in Phase 3+ |

## 6. Out of Scope (explicitly, for now)

- GraphQL API (optional, deferred past Phase 3)
- Fine-tuned in-house hallucination-detection model (Phase 0-3 use LLM-as-judge + retrieval-grounded scoring; a trained classifier is a post-Phase-3 research effort)
- Mobile native apps

## 7. Glossary

- **Claim**: an atomic, checkable factual assertion extracted from an AI response.
- **Evidence**: a retrieved passage + source metadata used to support/refute a claim.
- **Trust Score**: 0–100 aggregate confidence that an AI response is factually sound.
- **Hallucination**: a claim with no corroborating evidence, or evidence directly contradicting it.
