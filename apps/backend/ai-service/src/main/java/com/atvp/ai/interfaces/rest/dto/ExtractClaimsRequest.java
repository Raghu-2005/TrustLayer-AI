package com.atvp.ai.interfaces.rest.dto;

import jakarta.validation.constraints.NotBlank;

public record ExtractClaimsRequest(@NotBlank String text) {
}
