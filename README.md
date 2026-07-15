# Spring Boot Generative AI Backend

REST backend for a Gemini-powered chat workflow, built with Java 21, Spring Boot, PostgreSQL, Flyway, and a small React demo client.

I built this as a portfolio project for an AI backend developer internship. The focus is not a fancy chat UI. The focus is the backend work that tends to matter in production: clean REST contracts, database persistence, provider isolation, observable AI calls, validation, error mapping, and local developer ergonomics.

## What It Does

- Creates and manages AI conversations.
- Stores user and assistant messages in PostgreSQL.
- Calls Gemini through an `AiProviderClient` abstraction instead of hard-coding provider logic into controllers.
- Records each AI request with status, latency, model name, retry count, and provider error details.
- Exposes Swagger/OpenAPI docs for quick testing.
- Uses Flyway for repeatable database setup.
- Provides a lightweight React/Vite frontend for demoing the backend.
- Includes tests for controllers, services, repositories, health, and Gemini client request/response parsing.

## Tech Stack

| Area | Tools |
| --- | --- |
| Backend | Java 21, Spring Boot 3.5 |
| API | Spring Web, Bean Validation, Springdoc OpenAPI |
| Database | PostgreSQL, Spring Data JPA, Flyway |
| AI | Gemini REST API |
| Testing | JUnit 5, Mockito, H2 |
| Frontend demo | React, TypeScript, Vite |
| Local infra | Docker Compose |

## Architecture

```mermaid
flowchart LR
    Client[Swagger / React / API client] --> Api[Spring Boot REST API]
    Api --> Controllers[Controllers]
    Controllers --> Services[ConversationService / MessageService]
    Services --> Repositories[JPA Repositories]
    Repositories --> Postgres[(PostgreSQL)]
    Services --> Provider[AiProviderClient]
    Provider --> Gemini[Gemini API]
    Api --> Logs[Request ID + AI call logs]
```

The AI provider integration is intentionally behind an interface. That keeps the service layer testable and leaves room for another provider later, such as Claude or OpenAI, without rewriting the REST layer.

## Data Model

```mermaid
erDiagram
    CONVERSATIONS ||--o{ MESSAGES : has
    CONVERSATIONS ||--o{ AI_REQUESTS : logs

    CONVERSATIONS {
        uuid id PK
        varchar title
        text system_prompt
        varchar model_name
        varchar status
        timestamptz created_at
        timestamptz updated_at
    }

    MESSAGES {
        uuid id PK
        uuid conversation_id FK
        varchar role
        text content
        integer sequence_number
        bigint latency_ms
        varchar provider_request_id
        timestamptz created_at
    }

    AI_REQUESTS {
        uuid id PK
        uuid conversation_id FK
        varchar provider
        varchar model_name
        varchar request_status
        bigint latency_ms
        integer retry_count
        integer input_character_count
        integer output_character_count
        varchar error_code
        text error_message
        timestamptz created_at
    }
```

## API

| Method | Path | Purpose |
| --- | --- | --- |
| `GET` | `/actuator/health` | Health check |
| `POST` | `/api/v1/conversations` | Create a conversation |
| `GET` | `/api/v1/conversations` | List conversations |
| `GET` | `/api/v1/conversations/{conversationId}` | Read a conversation with messages |
| `DELETE` | `/api/v1/conversations/{conversationId}` | Delete a conversation |
| `POST` | `/api/v1/conversations/{conversationId}/messages` | Send a prompt to Gemini |
| `GET` | `/api/v1/conversations/{conversationId}/messages` | Read message history |
| `GET` | `/swagger-ui/index.html` | Swagger UI |
| `GET` | `/v3/api-docs` | OpenAPI JSON |

## Run Locally

Prerequisites:

- Java 21
- Docker Desktop
- Node.js and npm, only needed for the frontend demo
- A Gemini API key

Create `.env` from the example file:

```powershell
Copy-Item .env.example .env
```

Fill in your Gemini key:

```env
GEMINI_API_KEY=your_gemini_api_key
GEMINI_MODEL=gemini-2.5-flash
GEMINI_ALLOWED_MODELS=gemini-2.5-flash,gemini-3.5-flash,gemini-flash-latest
```

Start PostgreSQL:

```powershell
docker compose up -d postgres
```

Run the backend:

```powershell
.\mvnw.cmd spring-boot:run
```

Open:

- Health: `http://localhost:8080/actuator/health`
- Swagger: `http://localhost:8080/swagger-ui/index.html`

If `http://localhost:8080` shows a Spring Boot whitelabel 404 page, that is fine. This project exposes REST endpoints, not a homepage.

## Test The Main Flow In Swagger

Create a conversation with `POST /api/v1/conversations`:

```json
{
  "title": "GotoX Korea AI Backend Demo",
  "systemPrompt": "Answer concisely as a helpful AI assistant.",
  "modelName": "gemini-2.5-flash"
}
```

Copy the returned `id`, then call `POST /api/v1/conversations/{conversationId}/messages`:

```json
{
  "content": "Explain this exact project as a Java Spring Boot, PostgreSQL, Docker, and Gemini API backend portfolio project in 3 bullet points for an AI backend developer internship."
}
```

The expected result is:

- one `USER` message saved,
- one `ASSISTANT` message returned from Gemini,
- one `ai_requests` row with `SUCCESS`,
- message history returned in sequence order.

You can verify the database directly:

```powershell
docker exec ai-backend-postgres psql -U ai_backend -d ai_backend -c "select id, title, model_name, status from conversations order by created_at desc limit 5;"
```

## Frontend Demo

The frontend is a small demo client for the backend API.

```powershell
cd frontend
npm install
npm run dev
```

Open `http://localhost:5173`.

For production-like frontend builds:

```powershell
npm run build
```

## Tests

Backend:

```powershell
.\mvnw.cmd test
```

Frontend:

```powershell
cd frontend
npm run build
```

The backend test profile uses H2 in PostgreSQL compatibility mode and runs Flyway migrations. Live Gemini calls are not required for the automated tests.

## Configuration

The backend reads `.env` automatically through Spring Boot config import:

```yaml
spring:
  config:
    import: optional:file:.env[.properties]
```

Important variables:

| Variable | Default | Notes |
| --- | --- | --- |
| `GEMINI_API_KEY` | empty | Required for live Gemini calls |
| `GEMINI_MODEL` | `gemini-2.5-flash` | Default model used by the API |
| `GEMINI_ALLOWED_MODELS` | `gemini-2.5-flash,gemini-3.5-flash,gemini-flash-latest` | Request allow-list |
| `GEMINI_BASE_URL` | `https://generativelanguage.googleapis.com` | Gemini API base URL |
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `ai_backend` | PostgreSQL database |
| `DB_USERNAME` | `ai_backend` | PostgreSQL username |
| `DB_PASSWORD` | `change_me` | Local PostgreSQL password |
| `MAX_HISTORY_MESSAGES` | `20` | Number of previous messages sent to the AI provider |
| `AI_CONNECT_TIMEOUT_MS` | `3000` | Provider connect timeout |
| `AI_READ_TIMEOUT_MS` | `30000` | Provider read timeout |

`.env` is ignored by git. Use `.env.example` as the shareable template.

## Error Handling

The API returns consistent JSON errors for validation failures, missing conversations, and AI provider failures.

Provider mappings:

| Backend error code | HTTP status |
| --- | --- |
| `AI_PROVIDER_RATE_LIMIT` | `429` |
| `AI_PROVIDER_TIMEOUT` | `504` |
| `AI_PROVIDER_AUTHENTICATION` | `502` |
| `AI_PROVIDER_UNAVAILABLE` | `503` |

Every HTTP response includes an `x-request-id` header. AI calls are also logged with model name, status, latency, and provider error information when available.

## Why This Project Is Useful For An AI Backend Role

This project demonstrates the backend side of generative AI integration:

- It treats the model provider as an external dependency with failures, latency, and changing response shapes.
- It persists both product data and operational AI request data.
- It keeps controller code thin and moves business behavior into services.
- It uses migrations and repeatable local infrastructure instead of relying on manual database setup.
- It is simple enough to review quickly, but complete enough to run end-to-end.

## Current Scope

Included:

- REST API
- PostgreSQL persistence
- Gemini integration
- Swagger docs
- React demo
- Automated tests
- Docker Compose for PostgreSQL

Not included yet:

- Authentication
- Streaming responses
- RAG or vector search
- Multi-provider routing
- Backend Docker image
- CI pipeline
