package com.atvp.ai.interfaces.rest.dto;

import com.atvp.ai.application.dto.ClaimDraft;

public record ClaimDraftResponse(String text, String category, double certaintyWeight) {
    public static ClaimDraftResponse from(ClaimDraft draft) {
        return new ClaimDraftResponse(draft.text(), draft.category(), draft.certaintyWeight());
    }
}
