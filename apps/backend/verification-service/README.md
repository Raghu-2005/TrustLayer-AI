# Verification Service

Orchestrates the full pipeline: claim extraction (via ai-service) -> per-claim
evidence retrieval (via evidence-service) -> stance judging (via ai-service)
-> deterministic trust scoring (`TrustScoreCalculator`, this service's own
pure domain logic) -> persisted Verification Report.

## The trust-score algorithm

`domain/scoring/TrustScoreCalculator.java` implements the formula from
`docs/02-HLD.md` §7 exactly, and is a pure function with zero framework
dependencies — no Spring, no I/O. During development it was compiled and
exercised standalone (`javac` + a plain assertion harness, no JUnit/Gradle
needed) against 8 hand-designed scenarios before the JUnit suite was even
written; that process caught and fixed a real bug (a single low-credibility
source with nothing contradicting it was scoring too close to "fully
supported" — see the design note in `normalizeSupport()`).

## Run locally

Requires auth-service (for JWKS), ai-service, and evidence-service running.

```bash
export DB_HOST=localhost DB_PORT=5432 DB_NAME=atvp_verification DB_USER=atvp DB_PASSWORD=atvp
export REDIS_HOST=localhost REDIS_PORT=6379
export AUTH_JWKS_URI=http://localhost:8081/api/v1/auth/.well-known/jwks.json
export AI_SERVICE_URI=http://localhost:8084
export EVIDENCE_SERVICE_URI=http://localhost:8085
export INTERNAL_API_KEY=dev-internal-key-change-in-prod
./gradlew :apps:backend:verification-service:bootRun
```

## Tests

```bash
./gradlew :apps:backend:verification-service:test
```

Includes exhaustive table-driven tests for `TrustScoreCalculator` (well-
supported claims, no-evidence claims, contradiction-dominant hard-capping,
stance disagreement, evidence freshness decay, single-weak-source
under-confidence, tier-bonus gating) plus the `VerificationRequest` state
machine.
