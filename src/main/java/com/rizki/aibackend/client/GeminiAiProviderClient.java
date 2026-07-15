package com.rizki.aibackend.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.rizki.aibackend.config.AiBackendProperties;
import com.rizki.aibackend.enums.MessageRole;
import com.rizki.aibackend.exception.AiProviderAuthenticationException;
import com.rizki.aibackend.exception.AiProviderRateLimitException;
import com.rizki.aibackend.exception.AiProviderTimeoutException;
import com.rizki.aibackend.exception.AiProviderUnavailableException;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

@Component
public class GeminiAiProviderClient implements AiProviderClient {

    private static final String PROVIDER_NAME = "gemini";

    private final RestClient restClient;
    private final AiBackendProperties properties;

    public GeminiAiProviderClient(RestClient geminiRestClient, AiBackendProperties properties) {
        this.restClient = geminiRestClient;
        this.properties = properties;
    }

    @Override
    public String providerName() {
        return PROVIDER_NAME;
    }

    @Override
    public AiProviderResponse generate(AiProviderRequest request) {
        if (properties.gemini().apiKey() == null || properties.gemini().apiKey().isBlank()) {
            throw new AiProviderAuthenticationException("Gemini API key is not configured");
        }

        try {
            JsonNode response = restClient.post()
                    .uri(generateContentUri(request.modelName()))
                    .body(toGeminiRequest(request))
                    .retrieve()
                    .body(JsonNode.class);

            return toProviderResponse(response);
        } catch (HttpClientErrorException exception) {
            throw mapClientError(exception);
        } catch (HttpServerErrorException exception) {
            throw mapServerError(exception);
        } catch (RestClientResponseException exception) {
            throw mapResponseError(exception);
        } catch (ResourceAccessException exception) {
            if (isTimeout(exception)) {
                throw new AiProviderTimeoutException("Gemini request timed out");
            }
            throw new AiProviderUnavailableException("Gemini service is unavailable");
        } catch (HttpMessageNotReadableException exception) {
            throw new AiProviderUnavailableException("Gemini response could not be parsed");
        } catch (RestClientException exception) {
            throw new AiProviderUnavailableException("Gemini request failed");
        }
    }

    private URI generateContentUri(String modelName) {
        String modelPath = modelName.startsWith("models/") ? modelName : "models/" + modelName;
        return UriComponentsBuilder
                .fromPath("/v1beta/{model}:generateContent")
                .queryParam("key", properties.gemini().apiKey())
                .buildAndExpand(modelPath)
                .toUri();
    }

    private Map<String, Object> toGeminiRequest(AiProviderRequest request) {
        Map<String, Object> body = new LinkedHashMap<>();
        List<Map<String, Object>> contents = new ArrayList<>();
        for (AiMessage message : request.messages()) {
            if (message.role() == MessageRole.SYSTEM) {
                continue;
            }
            contents.add(geminiContent(toGeminiRole(message.role()), message.content()));
        }
        body.put("contents", contents);

        if (request.systemPrompt() != null && !request.systemPrompt().isBlank()) {
            body.put("systemInstruction", geminiContent(null, request.systemPrompt()));
        }

        return body;
    }

    private Map<String, Object> geminiContent(String role, String text) {
        Map<String, Object> content = new LinkedHashMap<>();
        if (role != null) {
            content.put("role", role);
        }
        content.put("parts", List.of(Map.of("text", text)));
        return content;
    }

    private String toGeminiRole(MessageRole role) {
        if (role == MessageRole.ASSISTANT) {
            return "model";
        }
        return "user";
    }

    private AiProviderResponse toProviderResponse(JsonNode response) {
        JsonNode candidates = response == null ? null : response.path("candidates");
        if (candidates == null || !candidates.isArray() || candidates.isEmpty()) {
            throw new AiProviderUnavailableException("Gemini returned an empty response");
        }

        JsonNode parts = candidates.get(0).path("content").path("parts");
        if (!parts.isArray() || parts.isEmpty()) {
            throw new AiProviderUnavailableException("Gemini returned a response without content");
        }

        StringBuilder contentBuilder = new StringBuilder();
        for (JsonNode part : parts) {
            String text = part.path("text").asText("");
            if (!text.isBlank()) {
                contentBuilder.append(text);
            }
        }

        String content = contentBuilder.toString().trim();

        if (content.isBlank()) {
            throw new AiProviderUnavailableException("Gemini returned an empty text response");
        }

        return new AiProviderResponse(
                content,
                response.path("responseId").asText(null),
                null,
                null
        );
    }

    private RuntimeException mapClientError(HttpClientErrorException exception) {
        HttpStatus status = HttpStatus.resolve(exception.getStatusCode().value());
        if (status == HttpStatus.FORBIDDEN || status == HttpStatus.UNAUTHORIZED) {
            return new AiProviderAuthenticationException("Gemini authentication failed");
        }
        if (status == HttpStatus.TOO_MANY_REQUESTS) {
            return new AiProviderRateLimitException("Gemini rate limit exceeded");
        }
        if (status == HttpStatus.REQUEST_TIMEOUT) {
            return new AiProviderTimeoutException("Gemini request timed out");
        }
        return new AiProviderUnavailableException("Gemini request failed with status " + exception.getStatusCode().value());
    }

    private RuntimeException mapServerError(HttpServerErrorException exception) {
        HttpStatus status = HttpStatus.resolve(exception.getStatusCode().value());
        if (status == HttpStatus.GATEWAY_TIMEOUT) {
            return new AiProviderTimeoutException("Gemini deadline exceeded");
        }
        if (status == HttpStatus.SERVICE_UNAVAILABLE) {
            return new AiProviderUnavailableException("Gemini service is unavailable");
        }
        return new AiProviderUnavailableException("Gemini server error with status " + exception.getStatusCode().value());
    }

    private RuntimeException mapResponseError(RestClientResponseException exception) {
        int status = exception.getStatusCode().value();
        if (status == HttpStatus.UNAUTHORIZED.value() || status == HttpStatus.FORBIDDEN.value()) {
            return new AiProviderAuthenticationException("Gemini authentication failed");
        }
        if (status == HttpStatus.TOO_MANY_REQUESTS.value()) {
            return new AiProviderRateLimitException("Gemini rate limit exceeded");
        }
        if (status == HttpStatus.REQUEST_TIMEOUT.value() || status == HttpStatus.GATEWAY_TIMEOUT.value()) {
            return new AiProviderTimeoutException("Gemini request timed out");
        }
        return new AiProviderUnavailableException("Gemini request failed with status " + status);
    }

    private boolean isTimeout(ResourceAccessException exception) {
        Throwable cause = exception.getCause();
        while (cause != null) {
            if (cause instanceof SocketTimeoutException) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

}
