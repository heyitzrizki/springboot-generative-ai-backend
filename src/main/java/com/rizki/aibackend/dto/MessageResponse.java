package com.rizki.aibackend.dto;

import com.rizki.aibackend.enums.MessageRole;
import java.time.Instant;
import java.util.UUID;

public record MessageResponse(
        UUID id,
        MessageRole role,
        String content,
        Integer sequenceNumber,
        Long latencyMs,
        String providerRequestId,
        Instant createdAt
) {
}
