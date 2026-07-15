package com.rizki.aibackend.service;

import com.rizki.aibackend.client.AiMessage;
import com.rizki.aibackend.client.AiProviderClient;
import com.rizki.aibackend.client.AiProviderRequest;
import com.rizki.aibackend.client.AiProviderResponse;
import com.rizki.aibackend.config.AiBackendProperties;
import com.rizki.aibackend.dto.MessageResponse;
import com.rizki.aibackend.dto.SendMessageRequest;
import com.rizki.aibackend.entity.AiRequest;
import com.rizki.aibackend.entity.Conversation;
import com.rizki.aibackend.entity.Message;
import com.rizki.aibackend.enums.MessageRole;
import com.rizki.aibackend.enums.RequestStatus;
import com.rizki.aibackend.exception.AiProviderException;
import com.rizki.aibackend.exception.ConversationNotFoundException;
import com.rizki.aibackend.exception.InvalidMessageException;
import com.rizki.aibackend.repository.AiRequestRepository;
import com.rizki.aibackend.repository.ConversationRepository;
import com.rizki.aibackend.repository.MessageRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MessageService {

    private static final Logger log = LoggerFactory.getLogger(MessageService.class);

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final AiRequestRepository aiRequestRepository;
    private final AiProviderClient aiProviderClient;
    private final AiBackendProperties properties;

    public MessageService(
            ConversationRepository conversationRepository,
            MessageRepository messageRepository,
            AiRequestRepository aiRequestRepository,
            AiProviderClient aiProviderClient,
            AiBackendProperties properties
    ) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.aiRequestRepository = aiRequestRepository;
        this.aiProviderClient = aiProviderClient;
        this.properties = properties;
    }

    @Transactional(noRollbackFor = AiProviderException.class)
    public MessageResponse sendMessage(UUID conversationId, SendMessageRequest request) {
        String content = normalizeContent(request.content());
        Conversation conversation = findConversation(conversationId);
        List<Message> history = limitedHistory(messageRepository.findByConversationIdOrderBySequenceNumberAsc(conversationId));

        AiRequest aiRequest = new AiRequest(
                conversation,
                aiProviderClient.providerName(),
                conversation.getModelName(),
                RequestStatus.PENDING
        );
        aiRequest.setInputCharacterCount(inputCharacterCount(conversation.getSystemPrompt(), history, content));
        aiRequest = aiRequestRepository.saveAndFlush(aiRequest);

        long start = System.nanoTime();
        try {
            log.info(
                    "ai_request_started conversationId={} provider={} model={} status={} retryCount={}",
                    conversationId,
                    aiProviderClient.providerName(),
                    conversation.getModelName(),
                    RequestStatus.PENDING,
                    aiRequest.getRetryCount()
            );

            AiProviderResponse providerResponse = aiProviderClient.generate(new AiProviderRequest(
                    conversationId,
                    conversation.getSystemPrompt(),
                    conversation.getModelName(),
                    toProviderMessages(history, content)
            ));

            long latencyMs = elapsedMillis(start);
            int nextSequenceNumber = nextSequenceNumber(conversationId);
            messageRepository.save(new Message(conversation, MessageRole.USER, content, nextSequenceNumber));

            Message assistantMessage = new Message(
                    conversation,
                    MessageRole.ASSISTANT,
                    providerResponse.content(),
                    nextSequenceNumber + 1
            );
            assistantMessage.setLatencyMs(latencyMs);
            assistantMessage.setProviderRequestId(providerResponse.providerRequestId());
            assistantMessage = messageRepository.save(assistantMessage);

            aiRequest.setRequestStatus(RequestStatus.SUCCESS);
            aiRequest.setLatencyMs(latencyMs);
            aiRequest.setOutputCharacterCount(providerResponse.content().length());
            aiRequestRepository.save(aiRequest);

            log.info(
                    "ai_request_completed conversationId={} provider={} model={} latencyMs={} status={} retryCount={}",
                    conversationId,
                    aiProviderClient.providerName(),
                    conversation.getModelName(),
                    latencyMs,
                    RequestStatus.SUCCESS,
                    aiRequest.getRetryCount()
            );

            return toMessageResponse(assistantMessage);
        } catch (AiProviderException exception) {
            aiRequest.setRequestStatus(RequestStatus.FAILED);
            aiRequest.setLatencyMs(elapsedMillis(start));
            aiRequest.setErrorCode(exception.getErrorCode());
            aiRequest.setErrorMessage(exception.getMessage());
            aiRequestRepository.saveAndFlush(aiRequest);

            log.warn(
                    "ai_request_failed conversationId={} provider={} model={} latencyMs={} status={} retryCount={} errorCode={}",
                    conversationId,
                    aiProviderClient.providerName(),
                    conversation.getModelName(),
                    aiRequest.getLatencyMs(),
                    RequestStatus.FAILED,
                    aiRequest.getRetryCount(),
                    exception.getErrorCode()
            );
            throw exception;
        }
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> getMessages(UUID conversationId) {
        if (!conversationRepository.existsById(conversationId)) {
            throw new ConversationNotFoundException(conversationId);
        }

        return messageRepository.findByConversationIdOrderBySequenceNumberAsc(conversationId)
                .stream()
                .map(this::toMessageResponse)
                .toList();
    }

    private Conversation findConversation(UUID conversationId) {
        return conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ConversationNotFoundException(conversationId));
    }

    private String normalizeContent(String content) {
        if (content == null || content.isBlank()) {
            throw new InvalidMessageException("Message must not be blank");
        }
        return content.trim();
    }

    private List<Message> limitedHistory(List<Message> messages) {
        int limit = properties.maxHistoryMessages();
        if (messages.size() <= limit) {
            return messages;
        }
        return messages.subList(messages.size() - limit, messages.size());
    }

    private List<AiMessage> toProviderMessages(List<Message> history, String currentUserMessage) {
        List<AiMessage> providerMessages = new ArrayList<>();
        for (Message message : history) {
            providerMessages.add(new AiMessage(message.getRole(), message.getContent()));
        }
        providerMessages.add(new AiMessage(MessageRole.USER, currentUserMessage));
        return providerMessages;
    }

    private int nextSequenceNumber(UUID conversationId) {
        return messageRepository.findTopByConversationIdOrderBySequenceNumberDesc(conversationId)
                .map(Message::getSequenceNumber)
                .orElse(0) + 1;
    }

    private Integer inputCharacterCount(String systemPrompt, List<Message> history, String currentUserMessage) {
        int count = currentUserMessage.length();
        if (systemPrompt != null) {
            count += systemPrompt.length();
        }
        for (Message message : history) {
            count += message.getContent().length();
        }
        return count;
    }

    private long elapsedMillis(long start) {
        return (System.nanoTime() - start) / 1_000_000;
    }

    private MessageResponse toMessageResponse(Message message) {
        return new MessageResponse(
                message.getId(),
                message.getRole(),
                message.getContent(),
                message.getSequenceNumber(),
                message.getLatencyMs(),
                message.getProviderRequestId(),
                message.getCreatedAt()
        );
    }
}
