CREATE TABLE conversations (
    id UUID PRIMARY KEY,
    title VARCHAR(120) NOT NULL,
    system_prompt TEXT,
    model_name VARCHAR(100) NOT NULL,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE TABLE messages (
    id UUID PRIMARY KEY,
    conversation_id UUID NOT NULL,
    role VARCHAR(30) NOT NULL,
    content TEXT NOT NULL,
    sequence_number INTEGER NOT NULL,
    latency_ms BIGINT,
    provider_request_id VARCHAR(120),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_messages_conversation
        FOREIGN KEY (conversation_id)
        REFERENCES conversations (id)
        ON DELETE CASCADE
);

CREATE TABLE ai_requests (
    id UUID PRIMARY KEY,
    conversation_id UUID NOT NULL,
    provider VARCHAR(40) NOT NULL,
    model_name VARCHAR(100) NOT NULL,
    request_status VARCHAR(30) NOT NULL,
    latency_ms BIGINT,
    retry_count INTEGER NOT NULL DEFAULT 0,
    input_character_count INTEGER,
    output_character_count INTEGER,
    error_code VARCHAR(80),
    error_message TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT fk_ai_requests_conversation
        FOREIGN KEY (conversation_id)
        REFERENCES conversations (id)
        ON DELETE CASCADE
);

CREATE INDEX idx_conversations_status ON conversations (status);
CREATE INDEX idx_messages_conversation_sequence ON messages (conversation_id, sequence_number);
CREATE INDEX idx_ai_requests_conversation_created ON ai_requests (conversation_id, created_at);
