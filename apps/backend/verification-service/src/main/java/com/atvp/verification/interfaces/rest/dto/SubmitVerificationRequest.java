package com.atvp.verification.interfaces.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record SubmitVerificationRequest(
        @NotBlank @Size(max = 20000) String text,
        String sourceModel,
        String orgId
) {
}
