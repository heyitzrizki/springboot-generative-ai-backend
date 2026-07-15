package com.rizki.aibackend.exception;

public abstract class AiProviderException extends RuntimeException {

    private final String errorCode;

    protected AiProviderException(String errorCode, String message) {
        super(message);
        this.errorCode = errorCode;
    }

    public String getErrorCode() {
        return errorCode;
    }
}
