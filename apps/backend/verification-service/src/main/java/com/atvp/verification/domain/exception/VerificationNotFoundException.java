package com.atvp.verification.domain.exception;

import com.atvp.kernel.exception.NotFoundException;

import java.util.UUID;

public class VerificationNotFoundException extends NotFoundException {
    public VerificationNotFoundException(UUID id) {
        super("VERIFICATION_NOT_FOUND", "Verification request [" + id + "] was not found");
    }
}
