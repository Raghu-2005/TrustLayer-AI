package com.atvp.auth.application.port;

public interface TotpVerifier {
    String generateSecret();
    String buildOtpAuthUri(String secret, String accountEmail);
    boolean verifyCode(String secret, String code);
}
