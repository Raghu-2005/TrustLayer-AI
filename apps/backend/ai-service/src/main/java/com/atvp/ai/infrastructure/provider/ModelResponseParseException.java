package com.atvp.ai.infrastructure.provider;

public class ModelResponseParseException extends RuntimeException {
    public ModelResponseParseException(String message, Throwable cause) {
        super(message, cause);
    }
}
