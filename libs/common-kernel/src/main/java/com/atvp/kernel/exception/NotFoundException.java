package com.atvp.kernel.exception;

public class NotFoundException extends DomainException {
    public NotFoundException(String errorCode, String message) {
        super(errorCode, message);
    }

    public static NotFoundException of(String entity, Object id) {
        return new NotFoundException(
                entity.toUpperCase() + "_NOT_FOUND",
                entity + " with id [" + id + "] was not found");
    }
}
