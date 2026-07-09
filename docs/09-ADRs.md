# Architecture Decision Records

## ADR-001: Backend language/framework
**Decision**: Java 21 + Spring Boot 3 across all services.
**Rationale**: Requested stack; mature ecosystem for Spring Security/Data/AI, strong
typing reduces defect rate in a system where correctness of scoring math matters.
**Alternatives considered**: Kotlin+Spring (rejected: team requested Java explicitly),
Node/NestJS (rejected: weaker fit for CPU-bound scoring + strict typing needs).

## ADR-002: Database-per-service via schema isolation, not separate clusters (initially)
**Decision**: One shared Postgres cluster, one schema per service, in Phase 0-2.
**Rationale**: Operationally simpler at low scale; still enforces logical
boundaries (no cross-schema joins in application code). Split to physically separate
databases only if a specific service's load profile demands it.

## ADR-003: Kafka as primary event bus, RabbitMQ for task-queue semantics
**Decision**: Domain events (fan-out, replay, multiple consumer groups) → Kafka.
Point-to-point job queues with per-message priority/retry (evidence-fetch workers) →
RabbitMQ.
**Rationale**: Using one tool for both forces awkward workarounds either way; the two
message patterns are genuinely different (log-based fan-out vs. queue-based work
distribution).

## ADR-004: LLM-as-judge + retrieval grounding for v1 hallucination detection (not a trained classifier)
**Decision**: Verdict generation combines retrieved evidence (deterministic ranking/
matching) with an LLM call constrained to only reason over the supplied evidence
(no open-book generation). The Trust Score formula itself is deterministic and
auditable (HLD §7), not a model output.
**Rationale**: A custom-trained hallucination classifier needs a labeled dataset this
project doesn't have yet. Grounding the judge call strictly in retrieved evidence
and keeping the scoring math outside the LLM keeps the system's most important
number (trust score) explainable and reproducible rather than an opaque model guess.
**Revisit**: once real usage data + human-labeled verdicts accumulate, a fine-tuned
classifier becomes a legitimate v2 investment (tracked in Roadmap Phase 3+).

## ADR-005: pgvector before a dedicated vector database
**Decision**: Start evidence embeddings in pgvector (same Postgres instance),
abstracted behind a `VectorStorePort` interface.
**Rationale**: Avoids operating a second stateful system before volume justifies it;
the port abstraction means swapping to Qdrant/Pinecone later is a config change, not
a rewrite.

## ADR-006: SSE over WebSocket for verification progress streaming
**Decision**: Use Server-Sent Events for the `/verifications/{id}/stream` endpoint.
**Rationale**: One-directional server→client progress updates; SSE is simpler
operationally (plain HTTP, works through standard proxies/load balancers) than
WebSocket for this specific use case. WebSocket remains available as a documented
option if bidirectional needs emerge later (e.g. collaborative review).
