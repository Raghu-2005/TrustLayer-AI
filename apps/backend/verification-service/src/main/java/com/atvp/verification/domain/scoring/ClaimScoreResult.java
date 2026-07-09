package com.atvp.verification.domain.scoring;

public record ClaimScoreResult(
        String claimId,
        double confidence,
        ClaimVerdict verdict,
        boolean hallucinationFlagged,
        ScoreBreakdown breakdown
) {
}
