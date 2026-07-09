package com.atvp.kernel.exception;

import java.util.List;

public class ValidationException extends DomainException {
    private final List<String> violations;

    public ValidationException(List<String> violations) {
        super("VALIDATION_FAILED", "Request failed validation: " + String.join("; ", violations));
        this.violations = violations;
    }

    public List<String> violations() {
        return violations;
    }
}
