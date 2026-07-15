package com.rizki.aibackend.controller;

import com.rizki.aibackend.dto.MessageResponse;
import com.rizki.aibackend.dto.SendMessageRequest;
import com.rizki.aibackend.service.MessageService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/conversations/{conversationId}/messages")
public class MessageController {

    private final MessageService messageService;

    public MessageController(MessageService messageService) {
        this.messageService = messageService;
    }

    @PostMapping
    public ResponseEntity<MessageResponse> sendMessage(
            @PathVariable UUID conversationId,
            @Valid @RequestBody SendMessageRequest request
    ) {
        return ResponseEntity.ok(messageService.sendMessage(conversationId, request));
    }

    @GetMapping
    public ResponseEntity<List<MessageResponse>> getMessages(@PathVariable UUID conversationId) {
        return ResponseEntity.ok(messageService.getMessages(conversationId));
    }
}
