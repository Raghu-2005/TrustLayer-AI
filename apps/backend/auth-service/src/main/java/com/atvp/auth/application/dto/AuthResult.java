package com.atvp.auth.application.dto;

/**
 * Result of a login attempt. When {@code mfaRequired} is true, no tokens are
 * issued yet — the client must resubmit with an mfaCode.
 */
public record AuthResult(TokenPair tokens, boolean mfaRequired) {
    public static AuthResult mfaChallenge() {
        return new AuthResult(null, true);
    }

    public static AuthResult success(TokenPair tokens) {
        return new AuthResult(tokens, false);
    }
}
