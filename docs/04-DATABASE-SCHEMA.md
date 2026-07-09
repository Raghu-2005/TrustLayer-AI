# Database Schema

Each microservice owns its own PostgreSQL schema (database-per-service via schema
isolation on a shared Postgres cluster for Phase 0–2; splits into separate physical
databases at Phase 3 scale if needed). No service reads another service's tables
directly — only via its published API or consumed events.

## ER Diagram — Core Domains

```mermaid
erDiagram
    USERS ||--o{ REFRESH_TOKENS : has
    USERS ||--o{ API_KEYS : owns
    USERS }o--o{ ORG_MEMBERS : "member of"
    ORGANIZATIONS ||--o{ ORG_MEMBERS : has
    ORGANIZATIONS ||--o{ WORKSPACES : has
    ORGANIZATIONS ||--|| SUBSCRIPTIONS : has

    USERS ||--o{ VERIFICATION_REQUESTS : submits
    ORGANIZATIONS ||--o{ VERIFICATION_REQUESTS : "scoped to"
    VERIFICATION_REQUESTS ||--o{ CLAIMS : contains
    CLAIMS ||--o{ CLAIM_EVIDENCE_LINKS : has
    EVIDENCE_ITEMS ||--o{ CLAIM_EVIDENCE_LINKS : "referenced by"
    EVIDENCE_SOURCES ||--o{ EVIDENCE_ITEMS : produces
    VERIFICATION_REQUESTS ||--|| VERIFICATION_REPORTS : produces

    USERS {
        uuid id PK
        text email UK
        text password_hash
        text mfa_secret
        text status
        timestamptz created_at
    }
    REFRESH_TOKENS {
        uuid id PK
        uuid user_id FK
        text token_hash
        uuid family_id
        timestamptz expires_at
        timestamptz revoked_at
    }
    API_KEYS {
        uuid id PK
        uuid user_id FK
        text key_prefix
        text key_hash
        text[] scopes
        timestamptz revoked_at
    }
    ORGANIZATIONS {
        uuid id PK
        text name
        text slug UK
        text claim_source_policy
    }
    ORG_MEMBERS {
        uuid org_id FK
        uuid user_id FK
        text role
        timestamptz joined_at
    }
    WORKSPACES {
        uuid id PK
        uuid org_id FK
        text name
    }
    SUBSCRIPTIONS {
        uuid id PK
        uuid org_id FK
        text plan
        text stripe_customer_id
        text status
        timestamptz renews_at
    }
    VERIFICATION_REQUESTS {
        uuid id PK
        uuid owner_id FK
        uuid org_id FK
        text raw_text
        text source_model
        text status
        timestamptz created_at
        timestamptz completed_at
    }
    CLAIMS {
        uuid id PK
        uuid request_id FK
        text text
        text category
        numeric certainty_weight
        int position
    }
    EVIDENCE_SOURCES {
        uuid id PK
        text name
        text tier
        numeric base_credibility
    }
    EVIDENCE_ITEMS {
        uuid id PK
        uuid source_id FK
        text passage
        text url
        timestamptz published_at
        vector embedding
    }
    CLAIM_EVIDENCE_LINKS {
        uuid claim_id FK
        uuid evidence_id FK
        text stance
        numeric relevance_score
    }
    VERIFICATION_REPORTS {
        uuid request_id PK FK
        numeric trust_score
        jsonb score_breakdown
        text explanation
        timestamptz computed_at
    }
```

## Flyway Migration Convention

- `V{n}__{description}.sql`, one logical change per file, forward-only (no destructive
  edits to shipped migrations — corrections are new migrations).
- Every table: `id UUID PRIMARY KEY DEFAULT gen_random_uuid()`, `created_at`,
  `updated_at` (trigger-maintained), soft-delete via `deleted_at` where applicable
  (never on `AUDIT_LOG`, which is append-only and immutable).
- Indexes: FK columns indexed by default; `CLAIMS(request_id)`,
  `CLAIM_EVIDENCE_LINKS(claim_id)`, `EVIDENCE_ITEMS` has an IVFFlat/HNSW index on
  `embedding` (pgvector) plus a GIN trigram index on `passage` for lexical fallback.

## Redis Key Namespaces

```
auth:refresh:{familyId}          -> active/rotated state
ratelimit:{apiKeyOrUserId}:{window} -> bucket counters
evidence:cache:{sha256(claim+category)} -> serialized EvidenceItem[]
verification:stream:{requestId}  -> pub/sub channel for SSE fan-out
idempotency:{key}                -> cached response (24h TTL)
```
