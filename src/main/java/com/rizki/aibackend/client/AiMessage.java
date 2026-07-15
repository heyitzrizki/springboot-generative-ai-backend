package com.rizki.aibackend.client;

import com.rizki.aibackend.enums.MessageRole;

public record AiMessage(
        MessageRole role,
        String content
) {
}
