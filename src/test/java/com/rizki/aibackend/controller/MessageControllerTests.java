package com.rizki.aibackend.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizki.aibackend.dto.MessageResponse;
import com.rizki.aibackend.dto.SendMessageRequest;
import com.rizki.aibackend.enums.MessageRole;
import com.rizki.aibackend.exception.AiProviderRateLimitException;
import com.rizki.aibackend.service.MessageService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(MessageController.class)
class MessageControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private MessageService messageService;

    @Test
    void sendMessageReturnsAssistantMessage() throws Exception {
        UUID conversationId = UUID.randomUUID();
        UUID messageId = UUID.randomUUID();
        when(messageService.sendMessage(eq(conversationId), any(SendMessageRequest.class)))
                .thenReturn(new MessageResponse(
                        messageId,
                        MessageRole.ASSISTANT,
                        "Hello from Gemini",
                        2,
                        123L,
                        "provider-123",
                        Instant.now()
                ));

        mockMvc.perform(post("/api/v1/conversations/{conversationId}/messages", conversationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SendMessageRequest("Hello"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(messageId.toString()))
                .andExpect(jsonPath("$.role").value("ASSISTANT"))
                .andExpect(jsonPath("$.content").value("Hello from Gemini"))
                .andExpect(jsonPath("$.latencyMs").value(123));
    }

    @Test
    void getMessagesReturnsConversationHistory() throws Exception {
        UUID conversationId = UUID.randomUUID();
        when(messageService.getMessages(conversationId))
                .thenReturn(List.of(new MessageResponse(
                        UUID.randomUUID(),
                        MessageRole.USER,
                        "Hello",
                        1,
                        null,
                        null,
                        Instant.now()
                )));

        mockMvc.perform(get("/api/v1/conversations/{conversationId}/messages", conversationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].role").value("USER"))
                .andExpect(jsonPath("$[0].content").value("Hello"));
    }

    @Test
    void sendMessageValidationErrorReturnsBadRequest() throws Exception {
        UUID conversationId = UUID.randomUUID();

        mockMvc.perform(post("/api/v1/conversations/{conversationId}/messages", conversationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SendMessageRequest(""))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message", containsString("content")));
    }

    @Test
    void mappedProviderRateLimitReturnsTooManyRequests() throws Exception {
        UUID conversationId = UUID.randomUUID();
        when(messageService.sendMessage(eq(conversationId), any(SendMessageRequest.class)))
                .thenThrow(new AiProviderRateLimitException("Gemini rate limit exceeded"));

        mockMvc.perform(post("/api/v1/conversations/{conversationId}/messages", conversationId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SendMessageRequest("Hello"))))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.errorCode").value("AI_PROVIDER_RATE_LIMIT"))
                .andExpect(jsonPath("$.path").value("/api/v1/conversations/" + conversationId + "/messages"));
    }
}
