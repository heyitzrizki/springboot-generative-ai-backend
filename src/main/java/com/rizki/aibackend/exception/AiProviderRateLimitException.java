package com.rizki.aibackend.exception;

public class AiProviderRateLimitException extends AiProviderException {

    public AiProviderRateLimitException(String message) {
        super("AI_PROVIDER_RATE_LIMIT", message);
    }
}
