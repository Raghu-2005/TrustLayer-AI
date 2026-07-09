package com.atvp.verification.domain.scoring;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic, explainable implementation of the trust-score algorithm
 * specified in docs/02-HLD.md §7. Deliberately a pure function: no I/O, no
 * randomness, no framework dependencies — every unit test can construct an
 * input by hand and assert an exact expected output, and the same input
 * will always produce the same output (auditable per ADR-004: the score
 * itself is never an opaque model guess).
 *
 * Weights (support/coverage/freshness/agreement/tierBonus = 0.35/0.20/0.15/0.20/0.10)
 * are intentionally hard constants here, matching the documented formula
 * exactly; if these ever need to become configurable, that's a deliberate
 * follow-up change to both this class and the HLD, not a silent drift.
 */
public final class TrustScoreCalculator {

    private static final double W_SUPPORT = 0.35;
    private static final double W_COVERAGE = 0.20;
    private static final double W_FRESHNESS = 0.15;
    private static final double W_AGREEMENT = 0.20;
    private static final double W_TIER_BONUS = 0.10;

    private static final double CONTRADICT_DOMINANT_CAP = 0.25;
    private static final double HALLUCINATION_CONFIDENCE_THRESHOLD = 0.35;

    private TrustScoreCalculator() {
        // static utility - no instances
    }

    public static TrustScoreResult score(List<ClaimScoreInput> claims) {
        if (claims == null || claims.isEmpty()) {
            throw new IllegalArgumentException("At least one claim is required to compute a trust score");
        }

        List<ClaimScoreResult> results = new ArrayList<>(claims.size());
        double weightedConfidenceSum = 0.0;
        double totalWeight = 0.0;

        for (ClaimScoreInput claim : claims) {
            ClaimScoreResult result = scoreClaim(claim);
            results.add(result);
            weightedConfidenceSum += claim.certaintyWeight() * result.confidence();
            totalWeight += claim.certaintyWeight();
        }

        double trustScore = 100.0 * weightedConfidenceSum / totalWeight;
        return new TrustScoreResult(round2(trustScore), results);
    }

    public static ClaimScoreResult scoreClaim(ClaimScoreInput input) {
        List<EvidenceSignal> evidence = input.evidence();

        double supportWeight = evidence.stream()
                .filter(e -> e.stance() == Stance.SUPPORTS)
                .mapToDouble(EvidenceSignal::credibility)
                .sum();
        double contradictWeight = evidence.stream()
                .filter(e -> e.stance() == Stance.CONTRADICTS)
                .mapToDouble(EvidenceSignal::credibility)
                .sum();

        double normalizedSupport = normalizeSupport(supportWeight, contradictWeight, input.expectedMinSources());
        double coverage = Math.min(1.0, (double) evidence.size() / input.expectedMinSources());
        double freshness = computeFreshness(evidence, input.freshnessHalfLifeDays());
        double agreement = computeAgreement(evidence);
        double tierBonus = computeTierBonus(evidence);

        double rawConfidence =
                W_SUPPORT * normalizedSupport
                        + W_COVERAGE * coverage
                        + W_FRESHNESS * freshness
                        + W_AGREEMENT * agreement
                        + W_TIER_BONUS * tierBonus;

        boolean contradictDominant = contradictWeight > supportWeight;
        boolean hardCapApplied = contradictDominant && rawConfidence > CONTRADICT_DOMINANT_CAP;
        double confidence = contradictDominant ? Math.min(rawConfidence, CONTRADICT_DOMINANT_CAP) : rawConfidence;
        confidence = clamp01(confidence);

        boolean hallucinationFlagged = confidence < HALLUCINATION_CONFIDENCE_THRESHOLD && contradictWeight > 0.0;

        ClaimVerdict verdict = determineVerdict(evidence.isEmpty(), contradictDominant, supportWeight, contradictWeight);

        ScoreBreakdown breakdown = new ScoreBreakdown(
                round4(normalizedSupport), round4(coverage), round4(freshness), round4(agreement),
                round4(tierBonus), round4(supportWeight), round4(contradictWeight),
                contradictDominant, hardCapApplied
        );

        return new ClaimScoreResult(input.claimId(), round4(confidence), verdict, hallucinationFlagged, breakdown);
    }

    /**
     * Maps (support - contradict) into [0, 1], scaled against
     * expectedMinSources so magnitude matters, not just direction. A single
     * low-credibility supporting source with nothing contradicting it must
     * NOT reach near-full support just because the ratio is favorable —
     * otherwise one weak source looks as convincing as several strong ones.
     * Full support (1.0) is reached once net weighted support equals or
     * exceeds expectedMinSources at full credibility; with no evidence at
     * all this is 0 — absence of evidence must never look like confirmation.
     */
    private static double normalizeSupport(double supportWeight, double contradictWeight, int expectedMinSources) {
        if (supportWeight == 0.0 && contradictWeight == 0.0) {
            return 0.0; // no evidence at all -> no support signal, not neutral
        }
        double net = supportWeight - contradictWeight;
        return clamp01(0.5 + 0.5 * (net / expectedMinSources));
    }

    /**
     * Exponential decay per evidence item based on age, weighted by
     * credibility, so a handful of stale-but-credible sources don't
     * outweigh one fresh authoritative one disproportionately.
     */
    private static double computeFreshness(List<EvidenceSignal> evidence, double halfLifeDays) {
        if (evidence.isEmpty()) {
            return 0.0;
        }
        double decayConstant = Math.log(2) / halfLifeDays;
        double weightedDecaySum = 0.0;
        double credibilitySum = 0.0;
        for (EvidenceSignal e : evidence) {
            double decay = Math.exp(-decayConstant * e.ageInDays());
            weightedDecaySum += decay * e.credibility();
            credibilitySum += e.credibility();
        }
        if (credibilitySum <= 0.0) {
            return 0.0;
        }
        return clamp01(weightedDecaySum / credibilitySum);
    }

    /**
     * 1 - normalized variance of stance across sources. Stance is treated
     * as a numeric value in [-1, 1] (CONTRADICTS/NEUTRAL/SUPPORTS); the
     * maximum possible variance for values in that range is 1.0 (an even
     * split between -1 and +1), so dividing by 1.0 already normalizes it.
     * No evidence at all means agreement cannot be established -> 0, not a
     * default "trivially agree."
     */
    private static double computeAgreement(List<EvidenceSignal> evidence) {
        if (evidence.isEmpty()) {
            return 0.0;
        }
        double mean = evidence.stream().mapToDouble(e -> e.stance().numericValue()).average().orElse(0.0);
        double variance = evidence.stream()
                .mapToDouble(e -> Math.pow(e.stance().numericValue() - mean, 2))
                .average()
                .orElse(0.0);
        return clamp01(1.0 - variance);
    }

    /**
     * Rewards claims backed by at least one high-tier supporting source
     * (government, peer-reviewed, official standards). Contradicting or
     * neutral evidence never earns a tier bonus — only evidence that
     * actually supports the claim should raise its score.
     */
    private static double computeTierBonus(List<EvidenceSignal> evidence) {
        return evidence.stream()
                .filter(e -> e.stance() == Stance.SUPPORTS)
                .mapToDouble(e -> e.tier().bonusWeight())
                .max()
                .orElse(0.0);
    }

    private static ClaimVerdict determineVerdict(boolean noEvidence, boolean contradictDominant,
                                                  double supportWeight, double contradictWeight) {
        if (noEvidence || (supportWeight == 0.0 && contradictWeight == 0.0)) {
            return ClaimVerdict.UNVERIFIABLE;
        }
        return contradictDominant ? ClaimVerdict.CONTRADICTED : ClaimVerdict.SUPPORTED;
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static double round4(double value) {
        return Math.round(value * 10000.0) / 10000.0;
    }
}
