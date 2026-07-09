package com.atvp.verification.domain.scoring;

/**
 * Per-category defaults for the two configurable inputs TrustScoreCalculator
 * needs beyond the evidence itself (see HLD.md §7: "shorter [half-life] for
 * fast-moving categories, longer for stable ones"). Kept as simple constants
 * here; if these need to be tuned per-organization later (SRS FR-17: org
 * claim-source policy), this is the class that grows a config-driven
 * override, not the calculator itself.
 */
public final class ScoringPolicy {

    private ScoringPolicy() {
    }

    public static int expectedMinSources(String category) {
        return switch (normalize(category)) {
            case "medical", "legal", "scientific" -> 3;
            case "statistical", "historical" -> 2;
            default -> 2;
        };
    }

    public static double freshnessHalfLifeDays(String category) {
        return switch (normalize(category)) {
            case "news", "statistical" -> 30.0;
            case "product_docs", "technical" -> 180.0;
            case "historical", "scientific" -> 3650.0; // ~10 years - stable facts decay very slowly
            case "legal" -> 365.0;
            default -> 365.0;
        };
    }

    private static String normalize(String category) {
        return category == null ? "" : category.toLowerCase().trim();
    }
}
