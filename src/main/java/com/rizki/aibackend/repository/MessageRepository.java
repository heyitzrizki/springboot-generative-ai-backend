package com.rizki.aibackend.repository;

import com.rizki.aibackend.entity.Message;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MessageRepository extends JpaRepository<Message, UUID> {

    List<Message> findByConversationIdOrderBySequenceNumberAsc(UUID conversationId);

    Optional<Message> findTopByConversationIdOrderBySequenceNumberDesc(UUID conversationId);
}
