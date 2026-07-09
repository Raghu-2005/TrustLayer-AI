package com.atvp.ai.interfaces.rest.dto;

import com.atvp.ai.application.dto.StanceJudgement;

public record StanceJudgementResponse(String stance, String reasoning) {
    public static StanceJudgementResponse from(StanceJudgement j) {
        return new StanceJudgementResponse(j.stance(), j.reasoning());
    }
}
