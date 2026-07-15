package com.rizki.aibackend.client;

import java.util.List;
import java.util.UUID;

public record AiProviderRequest(
        UUID conversationId,
        String systemPrompt,
        String modelName,
        List<AiMessage> messages
) {
}
