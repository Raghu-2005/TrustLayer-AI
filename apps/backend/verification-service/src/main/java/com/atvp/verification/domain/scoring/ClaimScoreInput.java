package com.atvp.verification.domain.scoring;

import java.util.List;

/**
 * Everything TrustScoreCalculator needs to score one claim. Deliberately a
 * plain input record with no persistence/service dependencies so the
 * calculator stays a pure function (see LLD.md: "pure function, 100% unit
 * tested with table-driven cases").
 *
 * @param claimId               identifier, carried through only for result correlation
 * @param certaintyWeight       1.0 for an ordinary claim, 2.0 for claims stated with high
 *                              rhetorical certainty ("always", "definitely", specific cited
 *                              numbers/dates) — see HLD.md §7
 * @param evidence              every retrieved evidence signal for this claim (may be empty)
 * @param expectedMinSources    coverage() reaches 1.0 once evidence.size() reaches this count
 * @param freshnessHalfLifeDays half-life (in days) used by the freshness decay function;
 *                              shorter for fast-moving categories (news/statistics), longer
 *                              for stable ones (historical facts, math)
 */
public record ClaimScoreInput(
        String claimId,
        double certaintyWeight,
        List<EvidenceSignal> evidence,
        int expectedMinSources,
        double freshnessHalfLifeDays
) {
    public ClaimScoreInput {
        if (certaintyWeight <= 0) {
            throw new IllegalArgumentException("certaintyWeight must be positive, got " + certaintyWeight);
        }
        if (expectedMinSources <= 0) {
            throw new IllegalArgumentException("expectedMinSources must be positive, got " + expectedMinSources);
        }
        if (freshnessHalfLifeDays <= 0) {
            throw new IllegalArgumentException("freshnessHalfLifeDays must be positive, got " + freshnessHalfLifeDays);
        }
        evidence = List.copyOf(evidence);
    }
}
