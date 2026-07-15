package com.rizki.aibackend.service;

import com.rizki.aibackend.config.AiBackendProperties;
import com.rizki.aibackend.dto.ConversationDetailResponse;
import com.rizki.aibackend.dto.ConversationResponse;
import com.rizki.aibackend.dto.CreateConversationRequest;
import com.rizki.aibackend.dto.MessageResponse;
import com.rizki.aibackend.entity.Conversation;
import com.rizki.aibackend.entity.Message;
import com.rizki.aibackend.exception.ConversationNotFoundException;
import com.rizki.aibackend.exception.InvalidConversationException;
import com.rizki.aibackend.repository.ConversationRepository;
import com.rizki.aibackend.repository.MessageRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConversationService {

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final AiBackendProperties properties;

    public ConversationService(
            ConversationRepository conversationRepository,
            MessageRepository messageRepository,
            AiBackendProperties properties
    ) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.properties = properties;
    }

    @Transactional
    public ConversationResponse createConversation(CreateConversationRequest request) {
        validateAllowedModel(request.modelName());

        Conversation conversation = conversationRepository.save(new Conversation(
                request.title().trim(),
                normalizeOptionalText(request.systemPrompt()),
                request.modelName().trim()
        ));

        return toConversationResponse(conversation);
    }

    @Transactional(readOnly = true)
    public List<ConversationResponse> getConversations() {
        return conversationRepository.findAll()
                .stream()
                .map(this::toConversationResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ConversationDetailResponse getConversation(UUID conversationId) {
        Conversation conversation = findConversation(conversationId);
        List<MessageResponse> messages = messageRepository
                .findByConversationIdOrderBySequenceNumberAsc(conversationId)
                .stream()
                .map(this::toMessageResponse)
                .toList();

        return toConversationDetailResponse(conversation, messages);
    }

    @Transactional
    public void deleteConversation(UUID conversationId) {
        if (!conversationRepository.existsById(conversationId)) {
            throw new ConversationNotFoundException(conversationId);
        }
        conversationRepository.deleteById(conversationId);
    }

    private Conversation findConversation(UUID conversationId) {
        return conversationRepository.findById(conversationId)
                .orElseThrow(() -> new ConversationNotFoundException(conversationId));
    }

    private void validateAllowedModel(String modelName) {
        String normalizedModelName = modelName.trim();
        boolean allowed = properties.allowedModels()
                .stream()
                .map(String::trim)
                .anyMatch(normalizedModelName::equals);

        if (!allowed) {
            throw new InvalidConversationException("Model name is not allowed: " + normalizedModelName);
        }
    }

    private String normalizeOptionalText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private ConversationResponse toConversationResponse(Conversation conversation) {
        return new ConversationResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getSystemPrompt(),
                conversation.getModelName(),
                conversation.getStatus(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt()
        );
    }

    private ConversationDetailResponse toConversationDetailResponse(
            Conversation conversation,
            List<MessageResponse> messages
    ) {
        return new ConversationDetailResponse(
                conversation.getId(),
                conversation.getTitle(),
                conversation.getSystemPrompt(),
                conversation.getModelName(),
                conversation.getStatus(),
                conversation.getCreatedAt(),
                conversation.getUpdatedAt(),
                messages
        );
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
