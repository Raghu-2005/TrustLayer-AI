package com.atvp.auth.domain.exception;

import com.atvp.kernel.exception.UnauthorizedException;

/**
 * Raised when a refresh token that was already rotated (or revoked) is
 * presented again. Per the reuse-detection pattern (see SECURITY-MODEL.md),
 * this is treated as a signal the token family may be compromised, so the
 * entire family is revoked, forcing re-authentication.
 */
public class TokenReuseDetectedException extends UnauthorizedException {
    public TokenReuseDetectedException() {
        super("REFRESH_TOKEN_REUSE_DETECTED",
                "This refresh token has already been used. All sessions in this token family have been revoked for safety.");
    }
}
