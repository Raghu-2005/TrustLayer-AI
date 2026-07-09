package com.atvp.verification.domain.scoring;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Table-driven tests for the pure trust-score algorithm (HLD.md §7). These
 * exact cases were hand-verified against the algorithm using a standalone
 * (non-Spring) compilation during development — see the design note this
 * uncovered: a single low-credibility source with nothing contradicting it
 * must NOT be treated as near-full support (that bug was caught and fixed
 * before this test suite was written).
 */
class TrustScoreCalculatorTest {

    @Test
    void wellSupportedClaim_scoresHighAndVerdictSupported() {
        var evidence = List.of(
                new EvidenceSignal(0.95, Stance.SUPPORTS, SourceTier.GOV, 10),
                new EvidenceSignal(0.9, Stance.SUPPORTS, SourceTier.PEER_REVIEWED, 30),
                new EvidenceSignal(0.8, Stance.SUPPORTS, SourceTier.OFFICIAL_DOCS, 5)
        );
        var result = TrustScoreCalculator.scoreClaim(new ClaimScoreInput("c1", 1.0, evidence, 2, 365));

        assertThat(result.confidence()).isGreaterThanOrEqualTo(0.8);
        assertThat(result.verdict()).isEqualTo(ClaimVerdict.SUPPORTED);
        assertThat(result.hallucinationFlagged()).isFalse();
    }

    @Test
    void noEvidence_isUnverifiableWithZeroConfidence_notFlaggedAsHallucination() {
        var result = TrustScoreCalculator.scoreClaim(new ClaimScoreInput("c2", 1.0, List.of(), 2, 365));

        assertThat(result.confidence()).isZero();
        assertThat(result.verdict()).isEqualTo(ClaimVerdict.UNVERIFIABLE);
        assertThat(result.hallucinationFlagged())
                .as("absence of evidence must never be flagged the same as active contradiction")
                .isFalse();
    }

    @Test
    void contradictionDominant_isHardCappedAndFlaggedAsHallucination() {
        var evidence = List.of(
                new EvidenceSignal(0.9, Stance.CONTRADICTS, SourceTier.GOV, 5),
                new EvidenceSignal(0.9, Stance.CONTRADICTS, SourceTier.PEER_REVIEWED, 5),
                new EvidenceSignal(0.3, Stance.SUPPORTS, SourceTier.COMMUNITY, 400)
        );
        var result = TrustScoreCalculator.scoreClaim(new ClaimScoreInput("c3", 1.0, evidence, 2, 180));

        assertThat(result.confidence()).isLessThanOrEqualTo(0.25);
        assertThat(result.verdict()).isEqualTo(ClaimVerdict.CONTRADICTED);
        assertThat(result.hallucinationFlagged()).isTrue();
        assertThat(result.breakdown().hardCapApplied()).isTrue();
    }

    @Test
    void unanimousStance_scoresHigherThanMixedStance() {
        var unanimous = List.of(
                new EvidenceSignal(0.8, Stance.SUPPORTS, SourceTier.OFFICIAL_DOCS, 20),
                new EvidenceSignal(0.8, Stance.SUPPORTS, SourceTier.OFFICIAL_DOCS, 20),
                new EvidenceSignal(0.8, Stance.SUPPORTS, SourceTier.OFFICIAL_DOCS, 20)
        );
        var mixed = List.of(
                new EvidenceSignal(0.8, Stance.SUPPORTS, SourceTier.OFFICIAL_DOCS, 20),
                new EvidenceSignal(0.1, Stance.CONTRADICTS, SourceTier.COMMUNITY, 20),
                new EvidenceSignal(0.8, Stance.SUPPORTS, SourceTier.OFFICIAL_DOCS, 20)
        );

        var unanimousResult = TrustScoreCalculator.scoreClaim(new ClaimScoreInput("c4a", 1.0, unanimous, 2, 180));
        var mixedResult = TrustScoreCalculator.scoreClaim(new ClaimScoreInput("c4b", 1.0, mixed, 2, 180));

        assertThat(unanimousResult.confidence()).isGreaterThan(mixedResult.confidence());
    }

    @Test
    void freshEvidence_scoresHigherThanStaleEvidence() {
        var fresh = List.of(new EvidenceSignal(0.9, Stance.SUPPORTS, SourceTier.GOV, 1));
        var stale = List.of(new EvidenceSignal(0.9, Stance.SUPPORTS, SourceTier.GOV, 3650));

        var freshResult = TrustScoreCalculator.scoreClaim(new ClaimScoreInput("c5a", 1.0, fresh, 1, 90));
        var staleResult = TrustScoreCalculator.scoreClaim(new ClaimScoreInput("c5b", 1.0, stale, 1, 90));

        assertThat(freshResult.confidence()).isGreaterThan(staleResult.confidence());
        assertThat(freshResult.breakdown().freshness()).isGreaterThan(0.95);
        assertThat(staleResult.breakdown().freshness()).isLessThan(0.05);
    }

    @Test
    void singleWeakSource_scoresLowButNonzero_notNearFullSupport() {
        var evidence = List.of(new EvidenceSignal(0.2, Stance.SUPPORTS, SourceTier.COMMUNITY, 100));
        var result = TrustScoreCalculator.scoreClaim(new ClaimScoreInput("c7", 1.0, evidence, 3, 180));

        assertThat(result.confidence()).isGreaterThan(0.0).isLessThan(0.6);
    }

    @Test
    void tierBonus_onlyAppliesWhenSupportingEvidenceExists() {
        var onlyContradictingGov = List.of(new EvidenceSignal(0.9, Stance.CONTRADICTS, SourceTier.GOV, 5));
        var result = TrustScoreCalculator.scoreClaim(new ClaimScoreInput("c8", 1.0, onlyContradictingGov, 1, 180));

        assertThat(result.breakdown().sourceTierBonus()).isZero();
    }

    @Test
    void aggregateTrustScore_weightsHighCertaintyClaimsMoreHeavily() {
        var strongEvidence = List.of(new EvidenceSignal(0.95, Stance.SUPPORTS, SourceTier.GOV, 5));
        var weakEvidence = List.<EvidenceSignal>of();

        double scoreWhenWeakClaimIsHighCertainty = TrustScoreCalculator.score(List.of(
                new ClaimScoreInput("strong", 1.0, strongEvidence, 1, 180),
                new ClaimScoreInput("weak", 2.0, weakEvidence, 1, 180)
        )).trustScore();

        double scoreWhenWeakClaimIsNormalCertainty = TrustScoreCalculator.score(List.of(
                new ClaimScoreInput("strong", 1.0, strongEvidence, 1, 180),
                new ClaimScoreInput("weak", 1.0, weakEvidence, 1, 180)
        )).trustScore();

        assertThat(scoreWhenWeakClaimIsHighCertainty).isLessThan(scoreWhenWeakClaimIsNormalCertainty);
    }

    @Test
    void score_rejectsEmptyClaimList() {
        assertThatThrownBy(() -> TrustScoreCalculator.score(List.of()))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void claimScoreInput_rejectsInvalidConstructorArguments() {
        assertThatThrownBy(() -> new ClaimScoreInput("x", 0.0, List.of(), 1, 90))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ClaimScoreInput("x", 1.0, List.of(), 0, 90))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ClaimScoreInput("x", 1.0, List.of(), 1, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void evidenceSignal_rejectsOutOfRangeCredibility() {
        assertThatThrownBy(() -> new EvidenceSignal(1.5, Stance.SUPPORTS, SourceTier.GOV, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new EvidenceSignal(-0.1, Stance.SUPPORTS, SourceTier.GOV, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new EvidenceSignal(0.5, Stance.SUPPORTS, SourceTier.GOV, -1))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
