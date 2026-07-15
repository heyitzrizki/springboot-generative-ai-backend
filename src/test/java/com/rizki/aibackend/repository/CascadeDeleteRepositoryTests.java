package com.rizki.aibackend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.rizki.aibackend.entity.AiRequest;
import com.rizki.aibackend.entity.Conversation;
import com.rizki.aibackend.entity.Message;
import com.rizki.aibackend.enums.MessageRole;
import com.rizki.aibackend.enums.RequestStatus;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CascadeDeleteRepositoryTests {

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private AiRequestRepository aiRequestRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void deleteConversationCascadesToMessagesAndAiRequests() {
        Conversation conversation = conversationRepository.saveAndFlush(
                new Conversation("Cascade check", null, "gemini-1.5-flash")
        );
        messageRepository.save(new Message(conversation, MessageRole.USER, "Hello", 1));
        aiRequestRepository.save(new AiRequest(conversation, "gemini", "gemini-1.5-flash", RequestStatus.PENDING));
        entityManager.flush();
        entityManager.clear();

        conversationRepository.deleteById(conversation.getId());
        conversationRepository.flush();
        entityManager.clear();

        assertThat(conversationRepository.existsById(conversation.getId())).isFalse();
        assertThat(messageRepository.count()).isZero();
        assertThat(aiRequestRepository.count()).isZero();
    }
}
