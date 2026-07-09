package com.atvp.auth.interfaces.rest.dto;

import com.atvp.auth.application.dto.MfaEnrollment;

public record MfaEnrollmentResponse(String secret, String otpAuthUri) {
    public static MfaEnrollmentResponse from(MfaEnrollment enrollment) {
        return new MfaEnrollmentResponse(enrollment.secret(), enrollment.otpAuthUri());
    }
}
