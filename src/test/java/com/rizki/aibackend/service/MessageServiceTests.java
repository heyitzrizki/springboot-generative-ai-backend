package com.rizki.aibackend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import com.rizki.aibackend.client.AiProviderClient;
import com.rizki.aibackend.client.AiProviderRequest;
import com.rizki.aibackend.client.AiProviderResponse;
import com.rizki.aibackend.dto.SendMessageRequest;
import com.rizki.aibackend.entity.Conversation;
import com.rizki.aibackend.enums.MessageRole;
import com.rizki.aibackend.enums.RequestStatus;
import com.rizki.aibackend.exception.AiProviderRateLimitException;
import com.rizki.aibackend.exception.AiProviderTimeoutException;
import com.rizki.aibackend.exception.AiProviderUnavailableException;
import com.rizki.aibackend.repository.AiRequestRepository;
import com.rizki.aibackend.repository.ConversationRepository;
import com.rizki.aibackend.repository.MessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@ActiveProfiles("test")
class MessageServiceTests {

    @Autowired
    private MessageService messageService;

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private AiRequestRepository aiRequestRepository;

    @MockitoBean
    private AiProviderClient aiProviderClient;

    @BeforeEach
    void setUp() {
        messageRepository.deleteAll();
        aiRequestRepository.deleteAll();
        conversationRepository.deleteAll();
        when(aiProviderClient.providerName()).thenReturn("gemini");
    }

    @Test
    void successfulAiResponsePersistsUserMessageAssistantMessageAndAiRequest() {
        Conversation conversation = conversationRepository.saveAndFlush(
                new Conversation("Portfolio Bot", "Be concise.", "gemini-1.5-flash")
        );
        when(aiProviderClient.generate(any(AiProviderRequest.class)))
                .thenReturn(new AiProviderResponse("Hello from Gemini", "provider-123", null, null));

        var response = messageService.sendMessage(
                conversation.getId(),
                new SendMessageRequest("Hello")
        );

        var messages = messageRepository.findByConversationIdOrderBySequenceNumberAsc(conversation.getId());
        var aiRequests = aiRequestRepository.findAll();

        assertThat(response.role()).isEqualTo(MessageRole.ASSISTANT);
        assertThat(response.content()).isEqualTo("Hello from Gemini");
        assertThat(messages).hasSize(2);
        assertThat(messages).extracting("role").containsExactly(MessageRole.USER, MessageRole.ASSISTANT);
        assertThat(messages).extracting("sequenceNumber").containsExactly(1, 2);
        assertThat(messages.get(1).getProviderRequestId()).isEqualTo("provider-123");
        assertThat(aiRequests).hasSize(1);
        assertThat(aiRequests.getFirst().getRequestStatus()).isEqualTo(RequestStatus.SUCCESS);
        assertThat(aiRequests.getFirst().getInputCharacterCount()).isEqualTo("Be concise.".length() + "Hello".length());
        assertThat(aiRequests.getFirst().getOutputCharacterCount()).isEqualTo("Hello from Gemini".length());
    }

    @Test
    void sendMessageIncludesLimitedConversationHistoryInProviderRequest() {
        Conversation conversation = conversationRepository.saveAndFlush(
                new Conversation("History Bot", null, "gemini-1.5-flash")
        );
        messageRepository.save(new com.rizki.aibackend.entity.Message(conversation, MessageRole.USER, "one", 1));
        messageRepository.save(new com.rizki.aibackend.entity.Message(conversation, MessageRole.ASSISTANT, "two", 2));
        messageRepository.flush();

        when(aiProviderClient.generate(any(AiProviderRequest.class)))
                .thenReturn(new AiProviderResponse("four", "provider-456", null, null));
        ArgumentCaptor<AiProviderRequest> captor = ArgumentCaptor.forClass(AiProviderRequest.class);

        messageService.sendMessage(conversation.getId(), new SendMessageRequest("three"));

        org.mockito.Mockito.verify(aiProviderClient).generate(captor.capture());
        assertThat(captor.getValue().messages())
                .extracting("content")
                .containsExactly("one", "two", "three");
    }

    @Test
    void providerTimeoutMarksAiRequestFailedAndDoesNotPersistMessages() {
        Conversation conversation = conversationRepository.saveAndFlush(
                new Conversation("Timeout Bot", null, "gemini-1.5-flash")
        );
        when(aiProviderClient.generate(any(AiProviderRequest.class)))
                .thenThrow(new AiProviderTimeoutException("Gemini request timed out"));

        assertThatThrownBy(() -> messageService.sendMessage(
                conversation.getId(),
                new SendMessageRequest("Hello")
        )).isInstanceOf(AiProviderTimeoutException.class);

        assertFailedAiRequestWithoutMessages(RequestStatus.FAILED, "AI_PROVIDER_TIMEOUT");
    }

    @Test
    void providerRateLimitMarksAiRequestFailedAndDoesNotPersistMessages() {
        Conversation conversation = conversationRepository.saveAndFlush(
                new Conversation("Rate Limit Bot", null, "gemini-1.5-flash")
        );
        when(aiProviderClient.generate(any(AiProviderRequest.class)))
                .thenThrow(new AiProviderRateLimitException("Gemini rate limit exceeded"));

        assertThatThrownBy(() -> messageService.sendMessage(
                conversation.getId(),
                new SendMessageRequest("Hello")
        )).isInstanceOf(AiProviderRateLimitException.class);

        assertFailedAiRequestWithoutMessages(RequestStatus.FAILED, "AI_PROVIDER_RATE_LIMIT");
    }

    @Test
    void providerUnavailableMarksAiRequestFailedAndDoesNotPersistMessages() {
        Conversation conversation = conversationRepository.saveAndFlush(
                new Conversation("Unavailable Bot", null, "gemini-1.5-flash")
        );
        when(aiProviderClient.generate(any(AiProviderRequest.class)))
                .thenThrow(new AiProviderUnavailableException("Gemini service is unavailable"));

        assertThatThrownBy(() -> messageService.sendMessage(
                conversation.getId(),
                new SendMessageRequest("Hello")
        )).isInstanceOf(AiProviderUnavailableException.class);

        assertFailedAiRequestWithoutMessages(RequestStatus.FAILED, "AI_PROVIDER_UNAVAILABLE");
    }

    private void assertFailedAiRequestWithoutMessages(RequestStatus status, String errorCode) {
        var aiRequests = aiRequestRepository.findAll();

        assertThat(messageRepository.count()).isZero();
        assertThat(aiRequests).hasSize(1);
        assertThat(aiRequests.getFirst().getRequestStatus()).isEqualTo(status);
        assertThat(aiRequests.getFirst().getErrorCode()).isEqualTo(errorCode);
    }
}
