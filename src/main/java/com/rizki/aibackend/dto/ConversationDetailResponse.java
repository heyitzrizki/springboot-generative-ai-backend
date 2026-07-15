package com.rizki.aibackend.dto;

import com.rizki.aibackend.enums.ConversationStatus;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record ConversationDetailResponse(
        UUID id,
        String title,
        String systemPrompt,
        String modelName,
        ConversationStatus status,
        Instant createdAt,
        Instant updatedAt,
        List<MessageResponse> messages
) {
}
