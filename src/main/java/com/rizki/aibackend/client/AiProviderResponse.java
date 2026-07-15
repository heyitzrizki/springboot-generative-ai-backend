package com.rizki.aibackend.client;

public record AiProviderResponse(
        String content,
        String providerRequestId,
        Integer inputCharacterCount,
        Integer outputCharacterCount
) {
}
