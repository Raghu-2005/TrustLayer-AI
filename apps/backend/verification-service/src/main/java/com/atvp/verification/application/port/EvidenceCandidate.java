package com.atvp.verification.application.port;

import java.time.Instant;

/**
 * One piece of evidence returned by evidence-service for a claim, before
 * ai-service has judged its stance. See application.port.AiServicePort#judge.
 */
public record EvidenceCandidate(
        String sourceName,
        String sourceTier, // "GOV" | "PEER_REVIEWED" | "OFFICIAL_DOCS" | "COMMUNITY"
        double credibility,
        String url,
        String passage,
        Instant publishedAt
) {
}
