import type {
  ApiError,
  Conversation,
  ConversationDetail,
  CreateConversationPayload,
  Message,
  SendMessagePayload
} from "../types";
import { ApiClientError } from "../types";

const rawBaseUrl = import.meta.env.VITE_BACKEND_BASE_URL || "";
const baseUrl = rawBaseUrl.endsWith("/") ? rawBaseUrl.slice(0, -1) : rawBaseUrl;

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${baseUrl}${path}`, {
    ...init,
    headers: {
      "Content-Type": "application/json",
      ...init?.headers
    }
  });

  if (!response.ok) {
    const details = await readApiError(response);
    throw new ApiClientError(details?.message || `Request failed with ${response.status}`, details);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return response.json() as Promise<T>;
}

async function readApiError(response: Response): Promise<ApiError | undefined> {
  try {
    return (await response.json()) as ApiError;
  } catch {
    return undefined;
  }
}

export const apiClient = {
  getHealth: () => request<{ status: string }>("/actuator/health"),
  getConversations: () => request<Conversation[]>("/api/v1/conversations"),
  createConversation: (payload: CreateConversationPayload) =>
    request<Conversation>("/api/v1/conversations", {
      method: "POST",
      body: JSON.stringify(payload)
    }),
  getConversation: (conversationId: string) =>
    request<ConversationDetail>(`/api/v1/conversations/${conversationId}`),
  getMessages: (conversationId: string) =>
    request<Message[]>(`/api/v1/conversations/${conversationId}/messages`),
  sendMessage: (conversationId: string, payload: SendMessagePayload) =>
    request<Message>(`/api/v1/conversations/${conversationId}/messages`, {
      method: "POST",
      body: JSON.stringify(payload)
    })
};
