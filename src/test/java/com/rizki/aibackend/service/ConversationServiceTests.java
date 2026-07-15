package com.rizki.aibackend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.rizki.aibackend.config.AiBackendProperties;
import com.rizki.aibackend.dto.CreateConversationRequest;
import com.rizki.aibackend.entity.Conversation;
import com.rizki.aibackend.exception.ConversationNotFoundException;
import com.rizki.aibackend.exception.InvalidConversationException;
import com.rizki.aibackend.repository.ConversationRepository;
import com.rizki.aibackend.repository.MessageRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class ConversationServiceTests {

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private MessageRepository messageRepository;

    private ConversationService conversationService;

    @BeforeEach
    void setUp() {
        AiBackendProperties properties = new AiBackendProperties(
                new AiBackendProperties.Gemini("", "gemini-1.5-flash", "https://generativelanguage.googleapis.com"),
                List.of("gemini-1.5-flash"),
                20,
                3000,
                30000
        );
        conversationService = new ConversationService(conversationRepository, messageRepository, properties);
    }

    @Test
    void createConversationPersistsTrimmedValues() {
        Conversation savedConversation = conversationWithId(
                new Conversation("Portfolio Bot", "Answer clearly.", "gemini-1.5-flash")
        );
        when(conversationRepository.save(any(Conversation.class))).thenReturn(savedConversation);

        var response = conversationService.createConversation(new CreateConversationRequest(
                " Portfolio Bot ",
                " Answer clearly. ",
                "gemini-1.5-flash"
        ));

        ArgumentCaptor<Conversation> captor = ArgumentCaptor.forClass(Conversation.class);
        verify(conversationRepository).save(captor.capture());
        assertThat(captor.getValue().getTitle()).isEqualTo("Portfolio Bot");
        assertThat(captor.getValue().getSystemPrompt()).isEqualTo("Answer clearly.");
        assertThat(response.title()).isEqualTo("Portfolio Bot");
        assertThat(response.id()).isNotNull();
    }

    @Test
    void createConversationRejectsUnknownModel() {
        assertThatThrownBy(() -> conversationService.createConversation(new CreateConversationRequest(
                "Unknown model",
                null,
                "unknown-model"
        ))).isInstanceOf(InvalidConversationException.class)
                .hasMessageContaining("Model name is not allowed");

        verify(conversationRepository, never()).save(any());
    }

    @Test
    void getConversationThrowsWhenMissing() {
        UUID conversationId = UUID.randomUUID();
        when(conversationRepository.findById(conversationId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> conversationService.getConversation(conversationId))
                .isInstanceOf(ConversationNotFoundException.class)
                .hasMessageContaining(conversationId.toString());
    }

    @Test
    void deleteConversationThrowsWhenMissing() {
        UUID conversationId = UUID.randomUUID();
        when(conversationRepository.existsById(conversationId)).thenReturn(false);

        assertThatThrownBy(() -> conversationService.deleteConversation(conversationId))
                .isInstanceOf(ConversationNotFoundException.class);

        verify(conversationRepository, never()).deleteById(conversationId);
    }

    private Conversation conversationWithId(Conversation conversation) {
        ReflectionTestUtils.setField(conversation, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(conversation, "createdAt", Instant.now());
        ReflectionTestUtils.setField(conversation, "updatedAt", Instant.now());
        return conversation;
    }
}
