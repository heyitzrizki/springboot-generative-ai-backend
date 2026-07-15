package com.rizki.aibackend.repository;

import com.rizki.aibackend.entity.AiRequest;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiRequestRepository extends JpaRepository<AiRequest, UUID> {
}
