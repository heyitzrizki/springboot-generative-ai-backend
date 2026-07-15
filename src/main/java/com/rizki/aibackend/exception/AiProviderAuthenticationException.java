package com.rizki.aibackend.exception;

public class AiProviderAuthenticationException extends AiProviderException {

    public AiProviderAuthenticationException(String message) {
        super("AI_PROVIDER_AUTHENTICATION_FAILED", message);
    }
}
