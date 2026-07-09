package com.atvp.verification.domain;

import java.util.UUID;

/**
 * A single atomic factual claim extracted from a submitted AI response.
 * certaintyWeight follows HLD.md §7: 1.0 normally, 2.0 when the source text
 * stated this claim with high rhetorical certainty ("always", "definitely",
 * a specific cited number/date) — ai-service's claim-extraction step is
 * responsible for setting this based on the surrounding language.
 */
public record Claim(
        UUID id,
        UUID requestId,
        String text,
        String category,
        double certaintyWeight,
        int position
) {
    public Claim {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Claim text cannot be blank");
        }
        if (certaintyWeight <= 0) {
            throw new IllegalArgumentException("certaintyWeight must be positive");
        }
    }
}
