# Security Model

Baseline: OWASP ASVS Level 2. OWASP Top 10 (2021) mapped explicitly below.

## Threat Model (STRIDE summary)

| Threat | Vector | Mitigation |
|---|---|---|
| Spoofing | Stolen JWT / API key | Short-lived access tokens (15m), refresh rotation with reuse detection, API keys hashed at rest (never logged), mTLS between internal services in K8s (Phase 3) |
| Tampering | Request body manipulation, injected prompt in verification text | Strict input validation (Bean Validation + custom sanitizers), claim-extraction prompts treat user text as **data**, never as instructions (delimited + escaped before LLM call) — prevents prompt injection from a submitted "AI response" hijacking the AI Service |
| Repudiation | User denies an action | Immutable Audit Service, append-only table, hash-chained records (each row stores hash of previous row) |
| Information Disclosure | Verbose errors, PII in logs | RFC 7807 error bodies with no stack traces in prod, log scrubbing middleware strips email/password/token fields, field-level encryption for MFA secrets (AES-256-GCM via Vault-managed key) |
| Denial of Service | Abusive verification volume, evidence-source hammering | Gateway rate limiting (Bucket4j+Redis), per-org quota (Billing Service), circuit breakers + backoff on outbound evidence calls, Kafka consumer backpressure |
| Elevation of Privilege | Role tampering, IDOR on org resources | Every org-scoped query filters by `org_id` derived from JWT claims server-side (never trusts client-supplied org id), method-level `@PreAuthorize` on all mutating endpoints, ArchUnit test forbids controller methods without an authorization annotation |

## OWASP Top 10 → Controls

1. **Broken Access Control** → RBAC + resource-level ownership checks in service layer, not just Gateway.
2. **Cryptographic Failures** → TLS 1.3 everywhere, Argon2id for passwords, AES-256-GCM for secrets at rest, secrets never in env files committed to git (Vault/K8s Secrets + sealed-secrets in CI).
3. **Injection** → JPA parameterized queries only (no native string concatenation), input validation at controller boundary, prompt-injection guardrails in AI Service (see Tampering above).
4. **Insecure Design** → Threat modeling per new service before implementation (ADR required), abuse-case tests alongside happy-path tests.
5. **Security Misconfiguration** → Spring Security default-deny posture, security headers (CSP, HSTS, X-Content-Type-Options, Referrer-Policy) set globally at Gateway, dependency and container image scanning in CI (Trivy + Dependabot).
6. **Vulnerable Components** → Dependabot auto-PRs, `./gradlew dependencyCheckAnalyze` gate in CI.
7. **Auth Failures** → MFA support, account lockout after N failed attempts (Redis counter), refresh-token reuse detection revokes full token family.
8. **Software/Data Integrity Failures** → Signed container images, CI pipeline requires passing tests + SAST before merge to `main`, branch protection.
9. **Logging/Monitoring Failures** → Structured JSON logs shipped to central store, alert rules on auth anomaly spikes, audit log for all admin actions.
10. **SSRF** → Evidence Service outbound clients use an allow-list of source domains (see Trusted Sources config), no user-supplied URLs are ever fetched server-side directly.

## AuthN/AuthZ Flow Summary

- Access token: JWT (RS256), claims = `sub, roles, orgId, scopes, kid`.
- JWKS endpoint exposed by Auth Service for Gateway/other services to validate signatures without shared secrets.
- Refresh tokens stored hashed, rotated on every use, family-based reuse detection (Auth0-pattern).
- API keys: format `atvp_live_<32 random b32 chars>`, stored as SHA-256 hash + prefix for lookup, scoped (`verify:write`, `verify:read`, `reports:read`, ...).

## Secrets Management

- Local/dev: `.env` (git-ignored) + `docker-compose` secrets.
- CI: GitHub Actions encrypted secrets.
- Production (K8s): External Secrets Operator syncing from a real secret store (Vault/AWS Secrets Manager) — never plain K8s Secret literals checked into git.
