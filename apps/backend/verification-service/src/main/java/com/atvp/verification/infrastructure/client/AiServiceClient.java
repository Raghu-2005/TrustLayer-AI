package com.atvp.verification.infrastructure.client;

import com.atvp.verification.application.port.AiServicePort;
import com.atvp.verification.application.port.ClaimDraft;
import com.atvp.verification.application.port.StanceJudgement;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Calls ai-service's internal endpoints. Internal service-to-service calls
 * are authenticated with a shared secret header rather than end-user JWTs
 * (see infrastructure.security.InternalServiceAuthFilter on the receiving
 * side) — full mTLS between services is a Phase 3 hardening item (see
 * docs/07-DEPLOYMENT-ARCHITECTURE.md).
 */
@Component
public class AiServiceClient implements AiServicePort {

    private final RestClient restClient;

    public AiServiceClient(@Value("${atvp.ai-service.base-url}") String baseUrl,
                            @Value("${atvp.internal-api-key}") String internalApiKey) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("X-Internal-Api-Key", internalApiKey)
                .build();
    }

    @Override
    @CircuitBreaker(name = "aiService")
    @Retry(name = "aiService")
    public List<ClaimDraft> extractClaims(String responseText) {
        var response = restClient.post()
                .uri("/internal/v1/ai/extract-claims")
                .body(new AiServiceDtos.ExtractClaimsRequest(responseText))
                .retrieve()
                .body(AiServiceDtos.ExtractClaimsResponse.class);

        if (response == null || response.claims() == null) {
            return List.of();
        }
        return response.claims().stream()
                .map(c -> new ClaimDraft(c.text(), c.category(), c.certaintyWeight()))
                .toList();
    }

    @Override
    @CircuitBreaker(name = "aiService")
    @Retry(name = "aiService")
    public List<StanceJudgement> judge(String claimText, List<String> evidencePassages) {
        if (evidencePassages.isEmpty()) {
            return List.of();
        }
        var response = restClient.post()
                .uri("/internal/v1/ai/judge")
                .body(new AiServiceDtos.JudgeRequest(claimText, evidencePassages))
                .retrieve()
                .body(AiServiceDtos.JudgeResponse.class);

        if (response == null || response.judgements() == null) {
            return evidencePassages.stream().map(p -> new StanceJudgement("NEUTRAL", "no response from ai-service")).toList();
        }
        return response.judgements().stream()
                .map(j -> new StanceJudgement(j.stance(), j.reasoning()))
                .toList();
    }
}
