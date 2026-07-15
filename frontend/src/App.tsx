import { ConversationForm } from "./components/ConversationForm";
import { ConversationList } from "./components/ConversationList";
import { MessageComposer } from "./components/MessageComposer";
import { MessageList } from "./components/MessageList";
import { useChatWorkspace } from "./hooks/useChatWorkspace";

function App() {
  const workspace = useChatWorkspace();

  return (
    <main className="app-shell">
      <aside className="sidebar">
        <div className="brand-block">
          <p className="eyebrow">AI Backend Demo</p>
          <h1>Generative AI Backend</h1>
          <div className="status-row">
            <span className={workspace.healthStatus === "UP" ? "status-dot up" : "status-dot"} />
            <span>Backend {workspace.healthStatus}</span>
          </div>
        </div>

        <ConversationForm onCreate={workspace.createConversation} />

        <section className="conversation-section">
          <div className="section-heading">
            <h2>Conversations</h2>
            <button type="button" onClick={workspace.refreshConversations}>
              Refresh
            </button>
          </div>
          <ConversationList
            conversations={workspace.conversations}
            selectedConversationId={workspace.selectedConversationId}
            isLoading={workspace.isLoadingConversations}
            onSelect={workspace.selectConversation}
          />
        </section>
      </aside>

      <section className="chat-panel">
        <header className="chat-header">
          <div>
            <p className="eyebrow">Conversation</p>
            <h2>{workspace.selectedConversation?.title || "No conversation selected"}</h2>
          </div>
          {workspace.selectedConversation ? (
            <div className="model-pill">{workspace.selectedConversation.modelName}</div>
          ) : null}
        </header>

        {workspace.error ? <div className="error-banner">{workspace.error}</div> : null}

        <MessageList messages={workspace.messages} isLoading={workspace.isLoadingMessages} />

        <MessageComposer
          disabled={!workspace.selectedConversationId}
          isSending={workspace.isSending}
          onSend={workspace.sendMessage}
        />
      </section>
    </main>
  );
}

export default App;
