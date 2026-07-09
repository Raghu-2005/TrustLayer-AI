package com.atvp.verification.domain;

import com.atvp.verification.domain.scoring.ClaimScoreResult;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record VerificationReport(
        UUID requestId,
        double trustScore,
        List<ClaimScoreResult> claimResults,
        String explanation,
        Instant computedAt
) {
    public VerificationReport {
        claimResults = List.copyOf(claimResults);
    }
}
