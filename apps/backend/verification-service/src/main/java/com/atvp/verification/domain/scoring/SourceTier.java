package com.atvp.verification.domain.scoring;

/**
 * Credibility tier of an evidence source, used both for the SourceRanker
 * (evidence-service) and as the "source_tier_bonus" term in the trust-score
 * formula (see HLD.md §7). Government/peer-reviewed/official-standard
 * sources (PubMed, gov TLDs, RFCs, NIST, OWASP, ...) are the highest tier;
 * community sources (Stack Overflow, wikis without editorial review) are
 * the lowest but still admissible.
 */
public enum SourceTier {
    GOV(1.0),
    PEER_REVIEWED(1.0),
    OFFICIAL_DOCS(0.7),
    COMMUNITY(0.3);

    private final double bonusWeight;

    SourceTier(double bonusWeight) {
        this.bonusWeight = bonusWeight;
    }

    public double bonusWeight() {
        return bonusWeight;
    }
}
