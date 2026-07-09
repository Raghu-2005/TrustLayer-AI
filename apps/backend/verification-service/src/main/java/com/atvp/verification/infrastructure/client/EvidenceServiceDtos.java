package com.atvp.verification.infrastructure.client;

import java.time.Instant;
import java.util.List;

final class EvidenceServiceDtos {
    private EvidenceServiceDtos() {
    }

    record SearchRequest(String claimText, String category) {
    }

    record EvidenceCandidateDto(String sourceName, String sourceTier, double credibility,
                                 String url, String passage, Instant publishedAt) {
    }

    record SearchResponse(List<EvidenceCandidateDto> evidence) {
    }
}
