package com.rizki.aibackend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateConversationRequest(
        @NotBlank(message = "Title is required")
        @Size(max = 120, message = "Title must be at most 120 characters")
        String title,

        @Size(max = 4000, message = "System prompt must be at most 4000 characters")
        String systemPrompt,

        @NotBlank(message = "Model name is required")
        @Size(max = 100, message = "Model name must be at most 100 characters")
        String modelName
) {
}
