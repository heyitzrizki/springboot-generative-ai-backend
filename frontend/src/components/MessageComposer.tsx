import { FormEvent, useState } from "react";

interface MessageComposerProps {
  disabled: boolean;
  isSending: boolean;
  onSend: (content: string) => Promise<void>;
}

export function MessageComposer({ disabled, isSending, onSend }: MessageComposerProps) {
  const [content, setContent] = useState("");
  const [localError, setLocalError] = useState<string | null>(null);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const trimmedContent = content.trim();

    if (!trimmedContent) {
      setLocalError("Message is required.");
      return;
    }

    setLocalError(null);
    await onSend(trimmedContent);
    setContent("");
  }

  return (
    <form className="message-composer" onSubmit={handleSubmit}>
      <textarea
        value={content}
        onChange={(event) => setContent(event.target.value)}
        maxLength={8000}
        placeholder={disabled ? "Create or select a conversation first" : "Ask Gemini through the backend..."}
        disabled={disabled || isSending}
        rows={3}
      />
      <div className="composer-actions">
        {localError ? <span className="field-error">{localError}</span> : <span>{content.length}/8000</span>}
        <button type="submit" disabled={disabled || isSending}>
          {isSending ? "Sending..." : "Send"}
        </button>
      </div>
    </form>
  );
}
