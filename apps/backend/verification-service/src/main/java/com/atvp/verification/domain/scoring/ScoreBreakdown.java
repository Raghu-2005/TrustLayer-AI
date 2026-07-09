package com.atvp.verification.domain.scoring;

/**
 * Every intermediate term behind a claim's confidence score, so the API/UI
 * can render a full "why this score" explanation (SRS FR-14) instead of a
 * bare number.
 */
public record ScoreBreakdown(
        double normalizedSupport,
        double coverage,
        double freshness,
        double agreement,
        double sourceTierBonus,
        double supportWeight,
        double contradictWeight,
        boolean contradictDominant,
        boolean hardCapApplied
) {
}
