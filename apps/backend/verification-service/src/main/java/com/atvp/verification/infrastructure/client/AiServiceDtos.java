package com.atvp.verification.infrastructure.client;

import java.util.List;

final class AiServiceDtos {
    private AiServiceDtos() {
    }

    record ExtractClaimsRequest(String text) {
    }

    record ClaimDraftDto(String text, String category, double certaintyWeight) {
    }

    record ExtractClaimsResponse(List<ClaimDraftDto> claims) {
    }

    record JudgeRequest(String claimText, List<String> evidencePassages) {
    }

    record StanceJudgementDto(String stance, String reasoning) {
    }

    record JudgeResponse(List<StanceJudgementDto> judgements) {
    }
}
