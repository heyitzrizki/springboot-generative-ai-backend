package com.rizki.aibackend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.rizki.aibackend.entity.Conversation;
import com.rizki.aibackend.enums.ConversationStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ConversationRepositoryTests {

    @Autowired
    private ConversationRepository conversationRepository;

    @Test
    void persistConversation() {
        Conversation saved = conversationRepository.saveAndFlush(
                new Conversation("Internship prep", "Be concise.", "gemini-1.5-flash")
        );

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getStatus()).isEqualTo(ConversationStatus.ACTIVE);
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
        assertThat(conversationRepository.findById(saved.getId())).isPresent();
    }
}
