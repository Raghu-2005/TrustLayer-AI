package com.atvp.verification.domain.scoring;

import java.util.List;

public record TrustScoreResult(double trustScore, List<ClaimScoreResult> claimResults) {
    public TrustScoreResult {
        claimResults = List.copyOf(claimResults);
    }
}
