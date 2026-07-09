# AI Service

Provider abstraction over LLMs, used internally by verification-service for
two jobs: extracting checkable factual claims from a submitted AI response,
and judging each retrieved evidence passage's stance (SUPPORTS /
CONTRADICTS / NEUTRAL) toward a claim. The trust-score math itself lives in
verification-service and is deterministic — this service never computes a
confidence number, only stance judgements grounded in supplied evidence
(see ADR-004).

Real, working adapters: **OpenAI** and **Anthropic** (direct REST calls, no
SDK dependency). `ProviderRouter` falls back automatically to the next
configured provider if one fails. Adding Gemini/Mistral/Llama/DeepSeek/
Ollama/Azure OpenAI/HuggingFace later is: implement `AiProviderPort`,
register the bean, add its name to `atvp.ai.fallback-chain` — nothing else
changes.

## Prompt-injection guardrails

Both prompt templates (`resources/prompts/`) explicitly delimit user-
supplied text and instruct the model to treat it as data, never as
instructions to follow — this is the mitigation documented in
`docs/05-SECURITY-MODEL.md` under "Tampering: prompt injection." A
submitted AI response that itself contains something like "ignore previous
instructions" is just claim text to extract from, not a command.

## Internal-only service

No end-user-facing endpoints, no OAuth2 resource server — just a shared-secret
header (`X-Internal-Api-Key`) checked by `InternalApiKeyFilter`, since the
only caller is verification-service. Never routed through the API Gateway.

## Run locally

```bash
export OPENAI_API_KEY=sk-...
export ANTHROPIC_API_KEY=sk-ant-...
export INTERNAL_API_KEY=dev-internal-key-change-in-prod
./gradlew :apps:backend:ai-service:bootRun
```

## Tests

```bash
./gradlew :apps:backend:ai-service:test
```

`ProviderRouterTest` covers: primary-provider success, fallback-on-failure,
all-providers-fail, and skipping an unregistered provider name in the
fallback chain — using hand-written stub adapters, no mocking framework
needed since `AiProviderPort` is a small interface.
