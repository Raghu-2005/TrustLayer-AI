# Low-Level Design (LLD)

Scope: Auth Service, Verification Service, Evidence Service, AI Service — the Phase 1/2
services. Others follow the same layering pattern once their turn comes.

## 1. Layering (applies to every backend service)

```
apps/backend/<service>/
  src/main/java/com/atvp/<service>/
    domain/            # entities, value objects, domain events, domain services — no framework deps
    application/        # use cases (CQRS: commands/ and queries/), ports (interfaces)
    infrastructure/
      persistence/       # JPA repositories, mappers (MapStruct), Flyway migrations
      messaging/         # Kafka producers/consumers
      client/            # outbound HTTP clients to other services / external APIs
      config/            # Spring config, security config, OpenAPI config
    interfaces/
      rest/              # controllers, DTOs, request/response mappers
      ws/                # WebSocket/SSE endpoints (verification-service only)
  src/main/resources/
    application.yml
    db/migration/         # Flyway V1__*.sql ...
  src/test/java/...        # mirrors main, unit + integration (Testcontainers)
```

Dependency rule: `interfaces` → `application` → `domain`; `infrastructure` implements
`application` ports. Domain layer has zero Spring/JPA annotations (pure Java + minimal
validation annotations at most), enforced by an ArchUnit test per service.

## 2. Auth Service — key classes

- `domain.User` (id, email, passwordHash, mfaSecret?, status, roles) — aggregate root
- `domain.RefreshToken` (id, userId, tokenHash, familyId, expiresAt, revokedAt) — rotation + reuse detection via `familyId`
- `application.command.RegisterUserCommand` / `RegisterUserHandler`
- `application.command.LoginCommand` / `LoginHandler` → emits `auth.login.failed` on bad attempt (rate-limit input for Evidence-based lockout)
- `application.command.RefreshTokenCommand` → detects reuse (family revoked ⇒ revoke entire family, force re-login)
- `infrastructure.security.JwtTokenProvider` (RS256, kid-based key rotation via JWKS endpoint)
- `infrastructure.security.PasswordEncoderConfig` (Argon2id, memory=19MB, iterations=2, per OWASP)
- `interfaces.rest.AuthController` → `/api/v1/auth/register|login|refresh|forgot-password|reset-password|mfa/enable|mfa/verify`
- `interfaces.rest.OAuthController` → delegates to Spring Security OAuth2 client (Google/GitHub/Microsoft), issues platform JWT on success

## 3. Verification Service — key classes

- `domain.VerificationRequest` (id, ownerId, orgId?, rawText, sourceModel?, status: PENDING|EXTRACTING|VERIFYING|COMPLETED|FAILED)
- `domain.Claim` (id, requestId, text, category, certaintyWeight, position)
- `domain.ClaimVerdict` (claimId, confidence, verdict: SUPPORTED|CONTRADICTED|UNVERIFIABLE, evidenceRefs[])
- `domain.VerificationReport` (requestId, trustScore, claims[], explanation, computedAt) — see §7 of HLD for scoring formula, implemented in `domain.scoring.TrustScoreCalculator` (pure function, 100% unit tested with table-driven cases)
- `application.command.SubmitVerificationHandler` → persists request, publishes `verification.pipeline.start` (internal, same-service async via `@TransactionalEventListener` or Kafka if cross-service)
- `application.saga.VerificationOrchestrator` — coordinates AI Service + Evidence Service calls per claim, with per-claim timeout + partial-failure tolerance (a claim that can't be verified is marked UNVERIFIABLE, not a pipeline failure)
- `interfaces.rest.VerificationController` → `POST /api/v1/verifications`, `GET /api/v1/verifications/{id}`, `GET /api/v1/verifications` (paginated)
- `interfaces.ws.VerificationStreamHandler` → SSE endpoint emitting per-claim events as the orchestrator completes each one

## 4. Evidence Service — key classes

- `domain.EvidenceSource` (id, name, tier: GOV|PEER_REVIEWED|OFFICIAL_DOCS|COMMUNITY, baseCredibility)
- `domain.EvidenceItem` (id, sourceId, claimQueryHash, passage, url, publishedAt, stance: SUPPORTS|CONTRADICTS|NEUTRAL, relevanceScore)
- `application.port.EvidenceProviderPort` (interface) — implemented per source:
  - `WikipediaProvider`, `PubMedProvider`, `SemanticScholarProvider`, `CrossRefProvider`, `ArxivProvider`, `MdnProvider`, `RfcProvider`, `NistProvider`, `OwaspProvider`, `GenericGovProvider`
- `application.query.GetEvidenceForClaimHandler` — cache-aside (Redis) on `hash(claimText+category)`, TTL by category (news-like claims: 6h; scientific: 30d)
- `infrastructure.client.*Client` — one Feign/WebClient per external API, each with its own circuit breaker (Resilience4j) so one dead source never blocks the batch
- Ranking: `application.service.SourceRanker` — `score = baseCredibility * recencyDecay * queryRelevance`

## 5. AI Service — key classes

- `application.port.AiProviderPort` — `extractClaims(text): List<ClaimDraft>`, `judge(claim, evidence[]): Verdict`
- Adapters: `OpenAiAdapter`, `AnthropicAdapter`, `GeminiAdapter`, `MistralAdapter`, `LlamaAdapter` (via Ollama/local), `DeepSeekAdapter`, `AzureOpenAiAdapter`, `HuggingFaceAdapter`
- `application.service.ProviderRouter` — selects adapter per org config (`preferredProvider`) with automatic fallback chain if primary provider errors/rate-limits
- Prompts are versioned templates under `resources/prompts/` (e.g. `claim-extraction.v1.st`, `judge.v1.st`), never string-concatenated ad hoc, so prompt changes are code-reviewed and testable via golden-file tests

## 6. Cross-cutting

- **Idempotency**: all POST endpoints accept `Idempotency-Key` header; Gateway + Redis dedupe window of 24h.
- **Rate limiting**: token-bucket per API key / per user, enforced at Gateway (Redis-backed, Bucket4j).
- **Error contract**: RFC 7807 Problem Details for all REST errors, single `GlobalExceptionHandler` per service.
- **Correlation**: every request carries `X-Request-Id`; propagated through Kafka headers and logged in every service via MDC.
