package com.atvp.auth.domain.exception;

import com.atvp.kernel.exception.DomainException;

/** Signals the caller must supply a valid MFA code to complete login. Mapped to HTTP 428. */
public class MfaRequiredException extends DomainException {
    public MfaRequiredException() {
        super("MFA_REQUIRED", "Multi-factor authentication code is required to complete login");
    }
}
