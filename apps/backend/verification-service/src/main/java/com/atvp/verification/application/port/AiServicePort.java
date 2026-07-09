package com.atvp.verification.application.port;

import java.util.List;

public interface AiServicePort {
    List<ClaimDraft> extractClaims(String responseText);

    /** Judges each evidence passage's stance toward the claim, in the same order as evidencePassages. */
    List<StanceJudgement> judge(String claimText, List<String> evidencePassages);
}
