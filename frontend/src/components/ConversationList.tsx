import type { Conversation } from "../types";

interface ConversationListProps {
  conversations: Conversation[];
  selectedConversationId: string | null;
  isLoading: boolean;
  onSelect: (conversationId: string) => void;
}

export function ConversationList({
  conversations,
  selectedConversationId,
  isLoading,
  onSelect
}: ConversationListProps) {
  if (isLoading && conversations.length === 0) {
    return <p className="muted">Loading conversations...</p>;
  }

  if (conversations.length === 0) {
    return <p className="muted">No conversations yet.</p>;
  }

  return (
    <div className="conversation-list">
      {conversations.map((conversation) => (
        <button
          className={conversation.id === selectedConversationId ? "conversation-item active" : "conversation-item"}
          key={conversation.id}
          onClick={() => onSelect(conversation.id)}
          type="button"
        >
          <span>{conversation.title}</span>
          <small>{conversation.modelName}</small>
        </button>
      ))}
    </div>
  );
}
