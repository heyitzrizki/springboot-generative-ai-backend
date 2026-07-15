import type { Message } from "../types";

interface MessageListProps {
  messages: Message[];
  isLoading: boolean;
}

function formatTime(value: string): string {
  return new Intl.DateTimeFormat(undefined, {
    hour: "2-digit",
    minute: "2-digit"
  }).format(new Date(value));
}

export function MessageList({ messages, isLoading }: MessageListProps) {
  if (isLoading) {
    return <div className="message-state">Loading messages...</div>;
  }

  if (messages.length === 0) {
    return <div className="message-state">Start the conversation with a prompt.</div>;
  }

  return (
    <div className="message-list">
      {messages.map((message) => (
        <article className={`message ${message.role.toLowerCase()}`} key={message.id}>
          <div className="message-meta">
            <span>{message.role.toLowerCase()}</span>
            <span>{formatTime(message.createdAt)}</span>
            {message.latencyMs !== null ? <span>{message.latencyMs} ms</span> : null}
          </div>
          <p>{message.content}</p>
        </article>
      ))}
    </div>
  );
}
