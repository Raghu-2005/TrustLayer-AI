package com.atvp.auth.domain.exception;

import com.atvp.kernel.exception.UnauthorizedException;

public class InvalidTokenException extends UnauthorizedException {
    public InvalidTokenException(String what) {
        super("INVALID_TOKEN", what + " is invalid or has expired");
    }
}
