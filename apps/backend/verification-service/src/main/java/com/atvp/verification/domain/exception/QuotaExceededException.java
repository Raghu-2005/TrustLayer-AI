package com.atvp.verification.domain.exception;

import com.atvp.kernel.exception.DomainException;

/** Mapped to HTTP 429 by the interfaces-layer exception handler. */
public class QuotaExceededException extends DomainException {
    public QuotaExceededException() {
        super("QUOTA_EXCEEDED", "Verification request quota exceeded for your current plan");
    }
}
