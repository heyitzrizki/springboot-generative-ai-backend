package com.rizki.aibackend.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.rizki.aibackend.entity.Conversation;
import com.rizki.aibackend.entity.Message;
import com.rizki.aibackend.enums.MessageRole;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest(showSql = false)
@ActiveProfiles("test")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class MessageRepositoryTests {

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private MessageRepository messageRepository;

    @Test
    void persistMessagesAndRetrieveInSequenceOrder() {
        Conversation conversation = conversationRepository.saveAndFlush(
                new Conversation("Ordered history", null, "gemini-1.5-flash")
        );

        messageRepository.save(new Message(conversation, MessageRole.ASSISTANT, "Second", 2));
        messageRepository.save(new Message(conversation, MessageRole.USER, "First", 1));
        messageRepository.flush();

        List<Message> messages = messageRepository.findByConversationIdOrderBySequenceNumberAsc(conversation.getId());

        assertThat(messages)
                .extracting(Message::getContent)
                .containsExactly("First", "Second");
        assertThat(messages)
                .extracting(Message::getSequenceNumber)
                .containsExactly(1, 2);
    }

    @Test
    void findLatestMessageBySequenceNumber() {
        Conversation conversation = conversationRepository.saveAndFlush(
                new Conversation("Latest sequence", null, "gemini-1.5-flash")
        );

        messageRepository.save(new Message(conversation, MessageRole.USER, "One", 1));
        messageRepository.save(new Message(conversation, MessageRole.ASSISTANT, "Two", 2));
        messageRepository.flush();

        assertThat(messageRepository.findTopByConversationIdOrderBySequenceNumberDesc(conversation.getId()))
                .isPresent()
                .get()
                .extracting(Message::getSequenceNumber)
                .isEqualTo(2);
    }
}
