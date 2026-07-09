package com.atvp.verification.interfaces.rest.dto;

import com.atvp.verification.domain.VerificationRequest;

public record SubmitVerificationResponse(String verificationId, String status) {
    public static SubmitVerificationResponse from(VerificationRequest request) {
        return new SubmitVerificationResponse(request.id().toString(), request.status().name());
    }
}
