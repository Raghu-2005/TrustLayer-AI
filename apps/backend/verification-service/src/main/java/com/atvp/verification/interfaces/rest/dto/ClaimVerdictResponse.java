package com.atvp.verification.interfaces.rest.dto;

import com.atvp.verification.domain.Claim;
import com.atvp.verification.domain.scoring.ClaimScoreResult;

public record ClaimVerdictResponse(
        String claimId,
        String text,
        String category,
        String verdict,
        double confidence,
        boolean hallucinationFlagged,
        Object breakdown
) {
    public static ClaimVerdictResponse from(Claim claim, ClaimScoreResult result) {
        return new ClaimVerdictResponse(
                claim.id().toString(), claim.text(), claim.category(),
                result.verdict().name(), result.confidence(), result.hallucinationFlagged(), result.breakdown());
    }
}
