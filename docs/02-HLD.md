# High-Level Design (HLD)
## AI Trust Verification Platform

## 1. System Context

```mermaid
C4Context
title System Context - AI Trust Verification Platform

Person(user, "User", "Individual / Org member verifying AI output")
Person(admin, "Platform Admin", "Internal operator")
System(atvp, "AI Trust Verification Platform", "Verifies AI-generated claims")
System_Ext(llms, "LLM Providers", "OpenAI, Anthropic, Gemini, etc.")
System_Ext(evidence, "Evidence Sources", "Wikipedia, PubMed, CrossRef, arXiv, gov APIs")
System_Ext(stripe, "Stripe", "Billing")
System_Ext(smtp, "Email Provider", "Transactional email")

Rel(user, atvp, "Submits AI response for verification, HTTPS/JSON")
Rel(admin, atvp, "Manages platform")
Rel(atvp, llms, "Optional: claim extraction / judge calls")
Rel(atvp, evidence, "Retrieves evidence")
Rel(atvp, stripe, "Subscription billing")
Rel(atvp, smtp, "Verification emails, notifications")
```

## 2. Microservice Topology

```mermaid
flowchart TB
    subgraph Client["Clients"]
        WEB[React SPA]
        SDK[API Consumers / SDKs]
    end

    subgraph Edge["Edge"]
        GW[API Gateway<br/>Spring Cloud Gateway]
    end

    subgraph Core["Core Services"]
        AUTH[Auth Service]
        USER[User Service]
        ORG[Organization Service]
        VERIFY[Verification Service]
        EVID[Evidence Service]
        AISVC[AI Service<br/>provider abstraction]
        SEARCH[Search Service]
        REPORT[Report Service]
        NOTIF[Notification Service]
        ANALYTICS[Analytics Service]
        BILLING[Billing Service]
        ADMIN[Admin Service]
        AUDIT[Audit Service]
    end

    subgraph Data["Data Layer"]
        PG[(PostgreSQL<br/>per-service schemas)]
        REDIS[(Redis)]
        ES[(OpenSearch)]
        VDB[(Vector DB - pgvector/Qdrant)]
        OBJ[(Object Storage - S3-compatible)]
    end

    subgraph MQ["Messaging"]
        KAFKA[[Kafka]]
    end

    WEB --> GW
    SDK --> GW
    GW --> AUTH
    GW --> USER
    GW --> ORG
    GW --> VERIFY
    GW --> REPORT
    GW --> BILLING
    GW --> ADMIN

    VERIFY --> AISVC
    VERIFY --> EVID
    VERIFY --> SEARCH
    VERIFY -. events .-> KAFKA
    EVID --> SEARCH
    EVID --> VDB
    SEARCH --> ES

    AUTH --> PG
    USER --> PG
    ORG --> PG
    VERIFY --> PG
    EVID --> PG
    BILLING --> PG
    ADMIN --> PG
    AUDIT --> PG

    AUTH --> REDIS
    VERIFY --> REDIS
    EVID --> REDIS

    KAFKA --> NOTIF
    KAFKA --> ANALYTICS
    KAFKA --> AUDIT
    KAFKA --> REPORT

    REPORT --> OBJ
```

## 3. Deployment View (Phase 0 target: Docker Compose; Phase 3: Kubernetes)

```mermaid
flowchart LR
    subgraph K8s["Kubernetes Cluster"]
        subgraph nsEdge["ns: edge"]
            IngressNGINX --> GWpods[gateway pods]
        end
        subgraph nsCore["ns: core-services"]
            AuthPods
            VerifyPods
            EvidPods
            AiPods
        end
        subgraph nsData["ns: data"]
            PGStateful[(Postgres StatefulSet / managed RDS)]
            RedisStateful[(Redis)]
            ESStateful[(OpenSearch)]
        end
        subgraph nsMq["ns: messaging"]
            KafkaStateful[[Kafka / Strimzi]]
        end
        subgraph nsObs["ns: observability"]
            Prom[Prometheus]
            Graf[Grafana]
            Otel[OTel Collector]
        end
    end
    GWpods --> AuthPods
    GWpods --> VerifyPods
    VerifyPods --> EvidPods
    VerifyPods --> AiPods
    AuthPods --> PGStateful
    VerifyPods --> PGStateful
    VerifyPods --> RedisStateful
    EvidPods --> ESStateful
    VerifyPods --> KafkaStateful
```

## 4. Service Responsibility Matrix

| Service | Responsibility | Owns Data | Sync API | Async Events (Kafka) |
|---|---|---|---|---|
| API Gateway | Routing, authn passthrough, rate limiting, request logging | none | REST in/out | — |
| Auth Service | Registration, login, MFA, tokens, OAuth | `auth` schema | REST | `auth.user.registered`, `auth.login.failed` |
| User Service | Profile, preferences | `users` schema | REST | `user.updated` |
| Organization Service | Orgs, workspaces, membership, roles | `orgs` schema | REST | `org.member.added` |
| Verification Service | Orchestrates pipeline, owns Verification Report | `verification` schema | REST + WS/SSE | `verification.completed`, `verification.claim.flagged` |
| Evidence Service | Retrieves/caches evidence from trusted sources | `evidence` schema + vector store | REST (internal) | `evidence.retrieved` |
| AI Service | Provider abstraction (OpenAI/Anthropic/Gemini/Ollama/...) for claim extraction & judge calls | none (stateless) | REST (internal) | — |
| Search Service | Hybrid BM25 + vector search over evidence corpus | OpenSearch index | REST (internal) | — |
| Notification Service | Email/in-app notifications | `notifications` schema | — | consumes `*.completed`, `*.failed` |
| Analytics Service | Usage metrics, dashboards | `analytics` schema (OLAP-friendly) | REST | consumes all domain events |
| Billing Service | Plans, Stripe integration, quota enforcement | `billing` schema | REST | `billing.plan.changed` |
| Admin Service | Platform-admin operations | reads via other services | REST | — |
| Report Service | Generates PDF/CSV/JSON exports | `reports` schema + object storage | REST | consumes `verification.completed` |
| Audit Service | Immutable audit trail | `audit` schema (append-only) | REST (read) | consumes all events |

## 5. AI Verification Pipeline (detail)

```mermaid
flowchart LR
    A[Raw AI Response] --> B[Claim Extraction<br/>AI Service: LLM-based decomposition]
    B --> C[Claim Classification<br/>category + checkability]
    C --> D[NER + Keyword Extraction]
    D --> E[Search Query Generation]
    E --> F[Evidence Retrieval<br/>Evidence Service -> trusted sources]
    F --> G[Source Ranking<br/>credibility x recency x relevance]
    G --> H[Fact Matching<br/>semantic similarity vs claim]
    H --> I{Evidence supports,<br/>contradicts, or absent?}
    I -->|supports| J[Confidence boost]
    I -->|contradicts| K[Hallucination flag]
    I -->|absent| L[Unverifiable flag]
    J --> M[Confidence Calculation]
    K --> M
    L --> M
    M --> N[Explanation Generation]
    N --> O[Final Verification Report]
```

## 6. Sequence — Submit Verification Request

```mermaid
sequenceDiagram
    actor U as User
    participant GW as API Gateway
    participant V as Verification Service
    participant AI as AI Service
    participant EV as Evidence Service
    participant S as Search Service
    participant K as Kafka
    participant N as Notification Service

    U->>GW: POST /api/v1/verifications {text}
    GW->>V: forward (JWT validated)
    V->>V: persist request (status=PENDING)
    V-->>U: 202 Accepted {verificationId}
    V->>AI: extract claims
    AI-->>V: [claims]
    loop each claim
        V->>EV: get evidence(claim)
        EV->>S: hybrid search
        S-->>EV: ranked passages
        EV-->>V: evidence[]
        V->>AI: judge(claim, evidence)
        AI-->>V: verdict + confidence
    end
    V->>V: aggregate trust score
    V->>K: publish verification.completed
    K->>N: notify user
    U->>GW: GET /api/v1/verifications/{id}
    GW->>V: forward
    V-->>U: 200 {report}
```

## 7. Trust Score Algorithm (v1, deterministic + explainable)

Per claim `c`, given evidence set `E`:

```
support(c)      = weighted count of sources marked SUPPORTS, weight = credibility(source)
contradict(c)   = weighted count of sources marked CONTRADICTS
coverage(c)     = min(1, |E| / EXPECTED_MIN_SOURCES)
freshness(c)    = decay function over source publish date (half-life configurable per category)
agreement(c)    = 1 - normalized variance of stance across sources

claim_confidence(c) =
      0.35 * normalize(support - contradict)
    + 0.20 * coverage
    + 0.15 * freshness
    + 0.20 * agreement
    + 0.10 * source_tier_bonus   # gov/peer-reviewed/RFC = highest tier

claim_confidence ∈ [0, 1]; contradict-dominant claims are hard-capped at ≤ 0.25
and flagged HALLUCINATION if claim_confidence < 0.35 and contradict(c) > 0.

trust_score(response) = 100 * Σ(weight_i * claim_confidence_i) / Σ(weight_i)
   where weight_i = 1 for standard claims, 2 for claims the AI response stated
   with high rhetorical certainty ("always", "definitely", cited numbers/dates).
```

Every intermediate term is stored on the Verification Report so the UI can render
a full breakdown ("why this score") per FR-14.

## 8. Technology Decisions (see ADRs in `06-ADRs/`)

- Backend: Java 21 + Spring Boot 3 (Gateway, Security, Data JPA, Spring AI for provider calls)
- Frontend: React 18 + TypeScript + Vite + Tailwind + Shadcn UI + React Query + Redux Toolkit
- Datastores: PostgreSQL (system of record, one schema per service), Redis (cache/rate-limit/session), OpenSearch (BM25 + kNN vector), pgvector as the initial vector store (Qdrant swap-in later via interface)
- Messaging: Kafka (primary event bus), RabbitMQ reserved for task-queue-style work (retry/DLQ semantics for evidence fetch jobs)
- Observability: OpenTelemetry SDK in every service → OTel Collector → Prometheus + Tempo/Jaeger, Grafana dashboards
- CI/CD: GitHub Actions → build/test/scan → push image → deploy (Argo CD or `kubectl apply` in Phase 3)
