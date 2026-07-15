package com.rizki.aibackend.entity;

import com.rizki.aibackend.enums.RequestStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ai_requests")
public class AiRequest {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false)
    private Conversation conversation;

    @Column(nullable = false, length = 40)
    private String provider;

    @Column(name = "model_name", nullable = false, length = 100)
    private String modelName;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_status", nullable = false, length = 30)
    private RequestStatus requestStatus;

    @Column(name = "latency_ms")
    private Long latencyMs;

    @Column(name = "retry_count", nullable = false)
    private Integer retryCount;

    @Column(name = "input_character_count")
    private Integer inputCharacterCount;

    @Column(name = "output_character_count")
    private Integer outputCharacterCount;

    @Column(name = "error_code", length = 80)
    private String errorCode;

    @Column(name = "error_message", columnDefinition = "text")
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected AiRequest() {
    }

    public AiRequest(Conversation conversation, String provider, String modelName, RequestStatus requestStatus) {
        this.conversation = conversation;
        this.provider = provider;
        this.modelName = modelName;
        this.requestStatus = requestStatus;
        this.retryCount = 0;
    }

    @PrePersist
    void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }
        if (retryCount == null) {
            retryCount = 0;
        }
        if (requestStatus == null) {
            requestStatus = RequestStatus.PENDING;
        }
        createdAt = Instant.now();
    }

    public UUID getId() {
        return id;
    }

    public Conversation getConversation() {
        return conversation;
    }

    public void setConversation(Conversation conversation) {
        this.conversation = conversation;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public RequestStatus getRequestStatus() {
        return requestStatus;
    }

    public void setRequestStatus(RequestStatus requestStatus) {
        this.requestStatus = requestStatus;
    }

    public Long getLatencyMs() {
        return latencyMs;
    }

    public void setLatencyMs(Long latencyMs) {
        this.latencyMs = latencyMs;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public Integer getInputCharacterCount() {
        return inputCharacterCount;
    }

    public void setInputCharacterCount(Integer inputCharacterCount) {
        this.inputCharacterCount = inputCharacterCount;
    }

    public Integer getOutputCharacterCount() {
        return outputCharacterCount;
    }

    public void setOutputCharacterCount(Integer outputCharacterCount) {
        this.outputCharacterCount = outputCharacterCount;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public void setErrorCode(String errorCode) {
        this.errorCode = errorCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
