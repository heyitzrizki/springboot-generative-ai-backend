export type ConversationStatus = "ACTIVE" | "ARCHIVED";
export type MessageRole = "SYSTEM" | "USER" | "ASSISTANT";

export interface Conversation {
  id: string;
  title: string;
  systemPrompt: string | null;
  modelName: string;
  status: ConversationStatus;
  createdAt: string;
  updatedAt: string;
}

export interface ConversationDetail extends Conversation {
  messages: Message[];
}

export interface Message {
  id: string;
  role: MessageRole;
  content: string;
  sequenceNumber: number;
  latencyMs: number | null;
  providerRequestId: string | null;
  createdAt: string;
}

export interface CreateConversationPayload {
  title: string;
  systemPrompt?: string;
  modelName: string;
}

export interface SendMessagePayload {
  content: string;
}

export interface ApiError {
  timestamp: string;
  status: number;
  errorCode: string;
  message: string;
  path: string;
}

export class ApiClientError extends Error {
  readonly details?: ApiError;

  constructor(message: string, details?: ApiError) {
    super(message);
    this.name = "ApiClientError";
    this.details = details;
  }
}
