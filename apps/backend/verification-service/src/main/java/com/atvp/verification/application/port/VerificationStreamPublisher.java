package com.atvp.verification.application.port;

import com.atvp.verification.domain.scoring.ClaimScoreResult;

import java.util.UUID;

/**
 * Publishes per-claim progress so the SSE endpoint can stream results as
 * they're computed rather than making the caller wait for the whole
 * response (SRS FR-16). Backed by Redis pub/sub (channel
 * "verification:stream:{requestId}", per docs/04-DATABASE-SCHEMA.md) so it
 * works across multiple verification-service replicas, not just in-process.
 */
public interface VerificationStreamPublisher {
    void publishClaimResult(UUID requestId, ClaimScoreResult result);
    void publishCompleted(UUID requestId, double trustScore);
    void publishFailed(UUID requestId, String reason);
}
