<div align="center">

# 🛡️ TrustLayer AI

### Verify every AI response before you trust it.

**An open-source verification middleware that catches LLM hallucinations, fabricated citations, and overconfident claims — before they reach your users.**

[![CI](https://img.shields.io/badge/CI-GitHub%20Actions-blue?logo=githubactions&logoColor=white)](.github/workflows)
[![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk&logoColor=white)](apps/backend)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3-brightgreen?logo=springboot&logoColor=white)](apps/backend)
[![React](https://img.shields.io/badge/React-18-61DAFB?logo=react&logoColor=white)](apps/frontend)
[![TypeScript](https://img.shields.io/badge/TypeScript-5-3178C6?logo=typescript&logoColor=white)](apps/frontend)
[![License: MIT](https://img.shields.io/badge/license-MIT-lightgrey)](LICENSE)
[![PRs Welcome](https://img.shields.io/badge/PRs-welcome-brightgreen)](.github/PULL_REQUEST_TEMPLATE.md)

[Quick Start](#-quick-start) · [Architecture](#-architecture) · [How It Works](#-how-scoring-works) · [Docs](#-full-documentation) · [Roadmap](#-roadmap) · [Contributing](#-contributing)

</div>

---

## Why this exists

ChatGPT, Claude, Gemini, and every other LLM occasionally hallucinate: fabricated
statistics, invented citations, outdated facts stated with total confidence.
**TrustLayer AI sits between your users and any LLM**, decomposes its output into
individual checkable claims, retrieves real evidence from trusted sources
(Wikipedia, PubMed, government sites, official docs...), and returns a
transparent, explainable **trust score** — not a black-box guess, a number you
can audit down to the last decimal.

If you've ever wanted "Cloudflare, but for AI-generated facts," this is that.

## ✨ Features

| | |
|---|---|
| 🔐 **Real auth** | Email/password + MFA (TOTP) + OAuth (Google/GitHub/Microsoft), JWT with rotating refresh tokens and reuse detection |
| 🧠 **Multi-provider AI** | OpenAI + Anthropic today, pluggable adapter interface for anything else tomorrow |
| 📊 **Explainable scoring** | Every trust score decomposes into support/coverage/freshness/agreement/tier-bonus — see exactly *why* |
| ⚡ **Live streaming** | Server-Sent Events push per-claim results as they're computed, not after a long wait |
| 🐳 **One command to run** | `docker compose up` — Postgres, Redis, every service, the frontend, all wired together |
| ✅ **Actually tested** | Domain logic validated with both JUnit *and* standalone compiled smoke tests during development — see [what that caught](apps/backend/verification-service/README.md) |

## 🚀 Quick Start

```bash
git clone https://github.com/<your-username>/trustlayer-ai.git
cd trustlayer-ai
cp .env.example .env          # optional: add OpenAI/Anthropic keys, OAuth creds
cd infrastructure/docker
docker compose up --build
```

Then open:
- **App** → http://localhost:5173
- **API Gateway** → http://localhost:8080
- **Mailpit** (dev email capture) → http://localhost:8025

No API keys? Everything except live LLM-backed verification (register, login,
MFA, OAuth, profile) works immediately with zero configuration.

## 🏗 Architecture

```mermaid
flowchart TB
    subgraph Client
        WEB[React SPA]
    end
    subgraph Edge
        GW[API Gateway<br/>JWT validation + rate limiting]
    end
    subgraph Core["Core Services"]
        AUTH[Auth Service]
        USER[User Service]
        VERIFY[Verification Service<br/>orchestrator + trust scoring]
        AI[AI Service<br/>OpenAI · Anthropic]
        EVID["Evidence Service<br/>(next up)"]
    end
    subgraph Data
        PG[(PostgreSQL)]
        REDIS[(Redis)]
    end

    WEB --> GW
    GW --> AUTH
    GW --> USER
    GW --> VERIFY
    VERIFY --> AI
    VERIFY -.-> EVID
    AUTH --> PG
    USER --> PG
    VERIFY --> PG
    VERIFY --> REDIS
```

Full system design — including the microservice topology this grows into,
sequence diagrams, and the trust-score algorithm's exact math — lives in
[`docs/02-HLD.md`](docs/02-HLD.md).

## 🧮 How scoring works

Every claim's confidence is a deterministic, auditable formula — never an
opaque model guess:

```
confidence = 0.35·support + 0.20·coverage + 0.15·freshness + 0.20·agreement + 0.10·tier_bonus
```

Contradicted claims are hard-capped and flagged as likely hallucinations.
Full derivation and worked examples: [`docs/02-HLD.md §7`](docs/02-HLD.md) and
[`TrustScoreCalculator`](apps/backend/verification-service/src/main/java/com/atvp/verification/domain/scoring/TrustScoreCalculator.java).

## 📦 What's built vs. in progress

| Phase | Status |
|---|---|
| **0 — Foundation** (SRS, HLD, LLD, schemas, ADRs) | ✅ Complete |
| **1 — Identity & Edge** (auth, gateway, user profiles, frontend) | ✅ Complete |
| **2 — Verification Core** (AI service, verification pipeline) | 🟡 In progress — evidence-service & search-service next |
| **3 — Org/Billing/Observability/K8s** | ⬜ Planned |

Full breakdown: [`CHANGELOG.md`](CHANGELOG.md) · [`docs/08-ROADMAP-AND-SPRINTS.md`](docs/08-ROADMAP-AND-SPRINTS.md)

## 📚 Full documentation

| Doc | Contents |
|---|---|
| [`docs/01-SRS.md`](docs/01-SRS.md) | Requirements — what & why |
| [`docs/02-HLD.md`](docs/02-HLD.md) | Architecture, diagrams, scoring algorithm |
| [`docs/03-LLD.md`](docs/03-LLD.md) | Class-level design per service |
| [`docs/04-DATABASE-SCHEMA.md`](docs/04-DATABASE-SCHEMA.md) | ER diagram, migrations |
| [`docs/05-SECURITY-MODEL.md`](docs/05-SECURITY-MODEL.md) | Threat model, OWASP mapping |
| [`docs/06-EVENT-MODEL.md`](docs/06-EVENT-MODEL.md) | Async/event contracts |
| [`docs/07-DEPLOYMENT-ARCHITECTURE.md`](docs/07-DEPLOYMENT-ARCHITECTURE.md) | CI/CD, K8s, scaling, DR |
| [`docs/08-ROADMAP-AND-SPRINTS.md`](docs/08-ROADMAP-AND-SPRINTS.md) | Delivery plan, Definition of Done |
| [`docs/09-ADRs.md`](docs/09-ADRs.md) | Key architecture decisions |
| [`docs/api-contracts/`](docs/api-contracts/) | OpenAPI specs |

## 🗂 Repository layout

```
apps/backend/auth-service/           # registration, login, MFA, OAuth, JWT lifecycle
apps/backend/api-gateway/            # routing, JWT validation, rate limiting
apps/backend/user-service/           # profile management
apps/backend/ai-service/             # OpenAI/Anthropic adapters, claim extraction & judging
apps/backend/verification-service/   # orchestration pipeline + trust-score algorithm
apps/frontend/                       # React + TypeScript SPA
libs/common-kernel/                  # shared exception handling, correlation-id filter
infrastructure/docker/               # docker-compose stack
docs/                                # SRS, HLD, LLD, ADRs, schemas, contracts
.github/workflows/                   # CI per service
```

Each service has its own README with standalone run instructions:
[auth](apps/backend/auth-service/README.md) ·
[gateway](apps/backend/api-gateway/README.md) ·
[user](apps/backend/user-service/README.md) ·
[ai](apps/backend/ai-service/README.md) ·
[verification](apps/backend/verification-service/README.md) ·
[frontend](apps/frontend/README.md)

## 🗺 Roadmap

- [x] Identity, auth, gateway, real frontend
- [x] AI provider abstraction (OpenAI + Anthropic)
- [x] Verification orchestration + explainable trust scoring
- [ ] Evidence retrieval (Wikipedia, PubMed, Semantic Scholar, CrossRef, arXiv)
- [ ] Hybrid search/caching layer (OpenSearch)
- [ ] Organizations, billing, notifications, analytics
- [ ] Kubernetes manifests, full observability stack

Vote on priorities or propose new ones in [Issues](../../issues).

## 🤝 Contributing

Contributions are very welcome — this is exactly the kind of project that
gets better with more eyes on the hallucination-detection logic. See
[`docs/08-ROADMAP-AND-SPRINTS.md`](docs/08-ROADMAP-AND-SPRINTS.md) for the
Definition of Done every module follows, and
[`.github/PULL_REQUEST_TEMPLATE.md`](.github/PULL_REQUEST_TEMPLATE.md) for
the PR checklist. Found this useful? **A ⭐ star helps a lot.**

## 📄 License

MIT — see [`LICENSE`](LICENSE).
