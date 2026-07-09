# Deployment Architecture

## Environments

| Env | Purpose | Infra |
|---|---|---|
| local | Developer machine | `docker-compose up` — all services + Postgres/Redis/OpenSearch/Kafka in containers |
| ci | Test/build | GitHub Actions runners, ephemeral Testcontainers per service |
| staging | Pre-prod validation | Kubernetes namespace `atvp-staging`, scaled-down replicas |
| production | Live traffic | Kubernetes, multi-AZ node pools, managed Postgres (RDS/Cloud SQL) + managed Kafka (MSK/Confluent Cloud) recommended over self-hosted stateful sets |

## CI/CD Pipeline (GitHub Actions)

```mermaid
flowchart LR
    A[Push / PR] --> B[Lint + Static Analysis]
    B --> C[Unit Tests]
    C --> D[Integration Tests<br/>Testcontainers]
    D --> E[Build Docker Images]
    E --> F[Container Scan<br/>Trivy]
    F --> G[Push to Registry<br/>GHCR]
    G -->|PR| H[Deploy to staging<br/>ephemeral namespace]
    G -->|main, tagged release| I[Deploy to production<br/>rolling update]
    I --> J[Post-deploy smoke tests]
    J --> K[Auto-rollback on failure]
```

Each backend service and the frontend has its own workflow file
(`.github/workflows/<service>.yml`) triggered on path filters, so unrelated services
don't rebuild on every commit. A shared `ci-common.yml` reusable workflow holds the
common lint/test/build steps.

## Kubernetes Layout

- Namespaces: `edge`, `core-services`, `data`, `messaging`, `observability`, per environment.
- Each service: `Deployment` + `Service` + `HorizontalPodAutoscaler` (CPU + custom metric: Kafka consumer lag for worker-style services) + `PodDisruptionBudget`.
- Config via `ConfigMap` (non-secret) + External Secrets Operator (secret) mounted as env vars.
- Ingress via NGINX Ingress Controller + cert-manager (Let's Encrypt) for TLS.
- Rolling updates by default; blue-green available for the Verification Service given
  its statefulness around in-flight SSE streams (drain old pods before terminating).

## Scaling Strategy

- Stateless services (Gateway, Auth, User, Org, Report, Admin): HPA on CPU/RPS.
- Verification Service: HPA on Kafka consumer lag for the orchestration workers +
  CPU for the REST-facing pods (split into two deployments: `verification-api` and
  `verification-worker`).
- Evidence Service: HPA on outbound call queue depth; per-external-source circuit
  breakers prevent one slow provider from starving worker threads.
- Database: read replicas for reporting/analytics queries; connection pooling via
  PgBouncer in front of the primary.

## Disaster Recovery & Backup

- Postgres: automated daily snapshots + continuous WAL archiving (PITR to any point
  in the last 7 days), cross-region snapshot copy weekly.
- Kafka: topic replication factor 3 in production; Evidence/Verification state is
  reconstructable from Postgres if a topic is lost (Kafka is a transport, not the
  system of record).
- Object storage (reports/exports): versioning enabled, lifecycle rule to cold
  storage after 90 days.
- RTO target: 4 hours. RPO target: 15 minutes (WAL shipping interval).
- Runbook: `docs/runbooks/disaster-recovery.md` (added when Phase 3 infra lands).

## Cost Levers (documented, not yet sized — real numbers depend on provider quotes)

- Managed Kafka vs self-hosted Strimzi — self-hosted cheaper at low volume, managed
  cheaper in ops-time once traffic justifies a dedicated on-call rotation.
- Evidence caching aggressively reduces external API spend (PubMed/Semantic
  Scholar/CrossRef are free but rate-limited; caching also protects against those
  limits, not just cost).
- Vector store: pgvector (no extra infra) until corpus/query volume outgrows a single
  Postgres instance, then evaluate managed Qdrant/Pinecone.
