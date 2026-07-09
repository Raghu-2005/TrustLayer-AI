# Event Model (Kafka)

All events are JSON, Avro-schema-registered (Confluent Schema Registry) once Phase 3
observability lands; Phase 1-2 use JSON Schema validated at producer side as an interim.

## Topic Naming

`atvp.<domain>.<event-name>.v<version>` — e.g. `atvp.verification.completed.v1`

## Core Events

| Topic | Producer | Consumers | Payload (key fields) |
|---|---|---|---|
| `atvp.auth.user-registered.v1` | Auth Service | Notification, Analytics, Audit | `userId, email, registeredAt` |
| `atvp.auth.login-failed.v1` | Auth Service | Audit, (future) fraud detection | `userId?, ip, reason, at` |
| `atvp.verification.submitted.v1` | Verification Service | Analytics, Audit | `requestId, ownerId, orgId?, at` |
| `atvp.verification.claim-flagged.v1` | Verification Service | Notification, Analytics | `requestId, claimId, verdict, confidence` |
| `atvp.verification.completed.v1` | Verification Service | Notification, Report, Analytics, Audit | `requestId, trustScore, claimCount, hallucinationCount, at` |
| `atvp.evidence.retrieved.v1` | Evidence Service | Analytics (evidence usage stats) | `claimId, sourceCount, cacheHit` |
| `atvp.org.member-added.v1` | Organization Service | Notification, Audit | `orgId, userId, role, at` |
| `atvp.billing.plan-changed.v1` | Billing Service | Analytics, Notification | `orgId, oldPlan, newPlan, at` |

## Delivery Semantics

- At-least-once delivery; all consumers are idempotent (dedupe by event `id` stored
  in a short-TTL Redis set or a `processed_events` table per consumer).
- Dead Letter Queue: `atvp.<domain>.<event>.dlq` after 3 retries with exponential
  backoff; DLQ entries alert on-call and are replayable via an admin tool.
- Ordering: partitioned by aggregate id (`requestId`, `userId`, `orgId`) so per-entity
  ordering is preserved; no global ordering guarantee across partitions.

## RabbitMQ (task-queue style, not domain events)

Used specifically for evidence-fetch worker jobs where per-job retry/priority
semantics (not pub/sub fan-out) are the natural fit:

- `evidence.fetch.default` / `evidence.fetch.priority` (org on paid plan → priority)
- `evidence.fetch.retry` (delayed retry via per-message TTL + dead-letter exchange)
- `evidence.fetch.dlq`
