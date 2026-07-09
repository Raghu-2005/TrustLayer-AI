package com.atvp.kernel.exception;

/**
 * Base type for all business-rule violations raised from the domain layer.
 * Framework-agnostic on purpose: the domain module must never depend on
 * Spring or HTTP concepts. Translation to an HTTP problem response happens
 * in each service's infrastructure/interfaces layer via
 * {@link com.atvp.kernel.web.GlobalExceptionHandlerSupport}.
 */
public abstract class DomainException extends RuntimeException {

    private final String errorCode;

    protected DomainException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    protected DomainException(String errorCode, String message, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public String errorCode() {
        return errorCode;
    }
}
