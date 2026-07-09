package com.atvp.ai.interfaces.rest.dto;

import java.util.List;

public record JudgeResponse(List<StanceJudgementResponse> judgements) {
}
