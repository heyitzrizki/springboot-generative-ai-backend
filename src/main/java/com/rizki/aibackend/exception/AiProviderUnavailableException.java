package com.rizki.aibackend.exception;

public class AiProviderUnavailableException extends AiProviderException {

    public AiProviderUnavailableException(String message) {
        super("AI_PROVIDER_UNAVAILABLE", message);
    }
}
