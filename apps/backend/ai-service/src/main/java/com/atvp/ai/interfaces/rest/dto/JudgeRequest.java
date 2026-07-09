package com.atvp.ai.interfaces.rest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record JudgeRequest(@NotBlank String claimText, @NotEmpty List<String> evidencePassages) {
}
