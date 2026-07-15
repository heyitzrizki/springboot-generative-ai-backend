package com.rizki.aibackend.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.rizki.aibackend.dto.ConversationDetailResponse;
import com.rizki.aibackend.dto.ConversationResponse;
import com.rizki.aibackend.dto.CreateConversationRequest;
import com.rizki.aibackend.enums.ConversationStatus;
import com.rizki.aibackend.exception.ConversationNotFoundException;
import com.rizki.aibackend.service.ConversationService;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ConversationController.class)
class ConversationControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ConversationService conversationService;

    @Test
    void createConversationReturnsCreatedResponse() throws Exception {
        UUID conversationId = UUID.randomUUID();
        Instant now = Instant.now();
        when(conversationService.createConversation(any(CreateConversationRequest.class)))
                .thenReturn(new ConversationResponse(
                        conversationId,
                        "Portfolio Bot",
                        "Be concise.",
                        "gemini-1.5-flash",
                        ConversationStatus.ACTIVE,
                        now,
                        now
                ));

        mockMvc.perform(post("/api/v1/conversations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateConversationRequest(
                                "Portfolio Bot",
                                "Be concise.",
                                "gemini-1.5-flash"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/v1/conversations/" + conversationId))
                .andExpect(jsonPath("$.id").value(conversationId.toString()))
                .andExpect(jsonPath("$.title").value("Portfolio Bot"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void getConversationReturnsDetailResponse() throws Exception {
        UUID conversationId = UUID.randomUUID();
        Instant now = Instant.now();
        when(conversationService.getConversation(conversationId))
                .thenReturn(new ConversationDetailResponse(
                        conversationId,
                        "Portfolio Bot",
                        null,
                        "gemini-1.5-flash",
                        ConversationStatus.ACTIVE,
                        now,
                        now,
                        List.of()
                ));

        mockMvc.perform(get("/api/v1/conversations/{conversationId}", conversationId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(conversationId.toString()))
                .andExpect(jsonPath("$.messages").isArray());
    }

    @Test
    void getConversationsReturnsList() throws Exception {
        UUID conversationId = UUID.randomUUID();
        Instant now = Instant.now();
        when(conversationService.getConversations())
                .thenReturn(List.of(new ConversationResponse(
                        conversationId,
                        "Portfolio Bot",
                        null,
                        "gemini-1.5-flash",
                        ConversationStatus.ACTIVE,
                        now,
                        now
                )));

        mockMvc.perform(get("/api/v1/conversations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(conversationId.toString()))
                .andExpect(jsonPath("$[0].title").value("Portfolio Bot"));
    }

    @Test
    void createConversationValidationErrorReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/conversations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateConversationRequest(
                                "",
                                null,
                                "gemini-1.5-flash"
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.message", containsString("title")))
                .andExpect(jsonPath("$.path").value("/api/v1/conversations"));
    }

    @Test
    void mappedExceptionReturnsNotFoundErrorResponse() throws Exception {
        UUID conversationId = UUID.randomUUID();
        when(conversationService.getConversation(conversationId))
                .thenThrow(new ConversationNotFoundException(conversationId));

        mockMvc.perform(get("/api/v1/conversations/{conversationId}", conversationId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.errorCode").value("CONVERSATION_NOT_FOUND"))
                .andExpect(jsonPath("$.path").value("/api/v1/conversations/" + conversationId));
    }

    @Test
    void deleteConversationReturnsNoContent() throws Exception {
        UUID conversationId = UUID.randomUUID();
        doNothing().when(conversationService).deleteConversation(conversationId);

        mockMvc.perform(delete("/api/v1/conversations/{conversationId}", conversationId))
                .andExpect(status().isNoContent());
    }
}
