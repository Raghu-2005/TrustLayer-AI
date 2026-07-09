package com.atvp.auth.application.dto;

public record MfaEnrollment(String secret, String otpAuthUri) {
}
