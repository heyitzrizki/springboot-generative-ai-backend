import { useCallback, useEffect, useMemo, useState } from "react";
import { apiClient } from "../api/client";
import type { Conversation, CreateConversationPayload, Message } from "../types";
import { ApiClientError } from "../types";

function getErrorMessage(error: unknown): string {
  if (error instanceof ApiClientError) {
    return error.details ? `${error.details.errorCode}: ${error.details.message}` : error.message;
  }

  if (error instanceof Error) {
    return error.message;
  }

  return "Something went wrong";
}

export function useChatWorkspace() {
  const [conversations, setConversations] = useState<Conversation[]>([]);
  const [selectedConversationId, setSelectedConversationId] = useState<string | null>(null);
  const [messages, setMessages] = useState<Message[]>([]);
  const [healthStatus, setHealthStatus] = useState<string>("UNKNOWN");
  const [isLoadingConversations, setIsLoadingConversations] = useState(false);
  const [isLoadingMessages, setIsLoadingMessages] = useState(false);
  const [isSending, setIsSending] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const selectedConversation = useMemo(
    () => conversations.find((conversation) => conversation.id === selectedConversationId) || null,
    [conversations, selectedConversationId]
  );

  const loadConversations = useCallback(async () => {
    setIsLoadingConversations(true);
    setError(null);
    try {
      const data = await apiClient.getConversations();
      setConversations(data);
      setSelectedConversationId((current) => current || data[0]?.id || null);
    } catch (loadError) {
      setError(getErrorMessage(loadError));
    } finally {
      setIsLoadingConversations(false);
    }
  }, []);

  const loadMessages = useCallback(async (conversationId: string) => {
    setIsLoadingMessages(true);
    setError(null);
    try {
      const data = await apiClient.getMessages(conversationId);
      setMessages(data);
    } catch (loadError) {
      setError(getErrorMessage(loadError));
    } finally {
      setIsLoadingMessages(false);
    }
  }, []);

  const checkHealth = useCallback(async () => {
    try {
      const health = await apiClient.getHealth();
      setHealthStatus(health.status);
    } catch {
      setHealthStatus("DOWN");
    }
  }, []);

  const createConversation = useCallback(
    async (payload: CreateConversationPayload) => {
      setError(null);
      const conversation = await apiClient.createConversation(payload);
      setConversations((current) => [conversation, ...current]);
      setSelectedConversationId(conversation.id);
      setMessages([]);
      return conversation;
    },
    []
  );

  const selectConversation = useCallback((conversationId: string) => {
    setSelectedConversationId(conversationId);
  }, []);

  const sendMessage = useCallback(
    async (content: string) => {
      if (!selectedConversationId || isSending) {
        return;
      }

      setIsSending(true);
      setError(null);
      try {
        await apiClient.sendMessage(selectedConversationId, { content });
        await loadMessages(selectedConversationId);
        await loadConversations();
      } catch (sendError) {
        setError(getErrorMessage(sendError));
      } finally {
        setIsSending(false);
      }
    },
    [isSending, loadConversations, loadMessages, selectedConversationId]
  );

  useEffect(() => {
    void checkHealth();
    void loadConversations();
  }, [checkHealth, loadConversations]);

  useEffect(() => {
    if (selectedConversationId) {
      void loadMessages(selectedConversationId);
    } else {
      setMessages([]);
    }
  }, [loadMessages, selectedConversationId]);

  return {
    conversations,
    selectedConversation,
    selectedConversationId,
    messages,
    healthStatus,
    isLoadingConversations,
    isLoadingMessages,
    isSending,
    error,
    createConversation,
    selectConversation,
    sendMessage,
    refreshConversations: loadConversations
  };
}
