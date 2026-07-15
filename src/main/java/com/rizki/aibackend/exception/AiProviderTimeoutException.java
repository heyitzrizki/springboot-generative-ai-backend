package com.rizki.aibackend.exception;

public class AiProviderTimeoutException extends AiProviderException {

    public AiProviderTimeoutException(String message) {
        super("AI_PROVIDER_TIMEOUT", message);
    }
}
