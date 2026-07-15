package com.rizki.aibackend.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;
import java.util.List;

@Validated
@ConfigurationProperties(prefix = "ai.backend")
public record AiBackendProperties(
        Gemini gemini,
        @NotEmpty List<String> allowedModels,
        @Min(1) int maxHistoryMessages,
        @Min(1) int connectTimeoutMs,
        @Min(1) int readTimeoutMs
) {

    public record Gemini(
            String apiKey,
            String model,
            String baseUrl
    ) {
    }
}
