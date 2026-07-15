import { FormEvent, useState } from "react";
import type { CreateConversationPayload } from "../types";

interface ConversationFormProps {
  onCreate: (payload: CreateConversationPayload) => Promise<unknown>;
}

const defaultModel = import.meta.env.VITE_DEFAULT_MODEL || "gemini-2.5-flash";

export function ConversationForm({ onCreate }: ConversationFormProps) {
  const [title, setTitle] = useState("");
  const [modelName, setModelName] = useState(defaultModel);
  const [systemPrompt, setSystemPrompt] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [formError, setFormError] = useState<string | null>(null);

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    const trimmedTitle = title.trim();

    if (!trimmedTitle) {
      setFormError("Title is required.");
      return;
    }

    setIsSubmitting(true);
    setFormError(null);
    try {
      await onCreate({
        title: trimmedTitle,
        modelName: modelName.trim(),
        systemPrompt: systemPrompt.trim() || undefined
      });
      setTitle("");
      setSystemPrompt("");
    } catch (error) {
      setFormError(error instanceof Error ? error.message : "Could not create conversation.");
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <form className="conversation-form" onSubmit={handleSubmit}>
      <label>
        Title
        <input
          value={title}
          onChange={(event) => setTitle(event.target.value)}
          maxLength={120}
          placeholder="Portfolio assistant"
        />
      </label>

      <label>
        Model
        <input
          value={modelName}
          onChange={(event) => setModelName(event.target.value)}
          maxLength={100}
        />
      </label>

      <label>
        System prompt
        <textarea
          value={systemPrompt}
          onChange={(event) => setSystemPrompt(event.target.value)}
          maxLength={4000}
          rows={3}
          placeholder="Optional behavior instructions"
        />
      </label>

      {formError ? <p className="field-error">{formError}</p> : null}

      <button type="submit" disabled={isSubmitting}>
        {isSubmitting ? "Creating..." : "New conversation"}
      </button>
    </form>
  );
}
