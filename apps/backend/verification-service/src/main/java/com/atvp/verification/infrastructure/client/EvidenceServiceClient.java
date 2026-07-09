package com.atvp.verification.infrastructure.client;

import com.atvp.verification.application.port.EvidenceCandidate;
import com.atvp.verification.application.port.EvidenceServicePort;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class EvidenceServiceClient implements EvidenceServicePort {

    private final RestClient restClient;

    public EvidenceServiceClient(@Value("${atvp.evidence-service.base-url}") String baseUrl,
                                  @Value("${atvp.internal-api-key}") String internalApiKey) {
        this.restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader("X-Internal-Api-Key", internalApiKey)
                .build();
    }

    @Override
    @CircuitBreaker(name = "evidenceService")
    @Retry(name = "evidenceService")
    public List<EvidenceCandidate> retrieveEvidence(String claimText, String category) {
        var response = restClient.post()
                .uri("/internal/v1/evidence/search")
                .body(new EvidenceServiceDtos.SearchRequest(claimText, category))
                .retrieve()
                .body(EvidenceServiceDtos.SearchResponse.class);

        if (response == null || response.evidence() == null) {
            return List.of();
        }
        return response.evidence().stream()
                .map(e -> new EvidenceCandidate(e.sourceName(), e.sourceTier(), e.credibility(),
                        e.url(), e.passage(), e.publishedAt()))
                .toList();
    }
}
