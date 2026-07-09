package com.atvp.auth.domain.exception;

import com.atvp.kernel.exception.UnauthorizedException;

public class InvalidMfaCodeException extends UnauthorizedException {
    public InvalidMfaCodeException() {
        super("INVALID_MFA_CODE", "The provided MFA code is invalid");
    }
}
