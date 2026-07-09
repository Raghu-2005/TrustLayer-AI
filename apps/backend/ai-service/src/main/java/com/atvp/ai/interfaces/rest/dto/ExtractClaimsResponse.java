package com.atvp.ai.interfaces.rest.dto;

import java.util.List;

public record ExtractClaimsResponse(List<ClaimDraftResponse> claims) {
}
