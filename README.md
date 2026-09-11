# Digitilius LLM Connection

Jmix 3 add-on: store OpenAI-compatible model connections in the database and
call chat / embeddings at runtime without restarting the host application.

Not an official Jmix add-on. Package prefix is `online.digitilius`, not `io.jmix`.

**Docs:** [user guide](docs/user-guide.md) · [руководство](docs/user-guide-ru.md) ·
[demo scenarios](docs/demo.md) · [сценарии демо](docs/demo-ru.md) ·
[architecture / adapters](docs/architecture.md) · [устройство / адаптеры](docs/architecture-ru.md)

## What it does

- List and edit connections in **LLM → LLM connections**
- Providers: **OpenAI-compatible** and **OpenRouter** (same HTTP API, different default base URL)
- Purpose: chat, embeddings, or both
- One **default** enabled connection for the host app
- **Live** status on the list (`GET /v1/models`)
- Test chat / test embeddings from the detail view
- If the table is empty or nothing is enabled, fall back to environment properties

## Demo

Thin Jmix 3 app with HSQL. Not published.

```bash
export DIGITILIUS_LLM_API_KEY=sk-...
./gradlew :llm-connection-demo:bootRun
```

Open `http://localhost:8084` (`admin` / `admin`). Walk through [demo scenarios](docs/demo.md).

## Modules

- `llm-connection-starter` — entity, resolver, chat/embed client
- `llm-connection-flowui-starter` — list/detail UI and menu
- `llm-connection-demo` — sample host application

## Host application

```gradle
implementation 'online.digitilius:llm-connection-starter:0.1.0-SNAPSHOT'
implementation 'online.digitilius:llm-connection-flowui-starter:0.1.0-SNAPSHOT'
```

Include the add-on changelog from the host master changelog (or rely on the
module’s Liquibase registration):

```xml
<include file="/online/digitilius/llmconnection/liquibase/changelog.xml"/>
```

Assign role **LLM connection manager** (`dllm-llm-connection-manager`) to users
who may edit API keys. Host `Full Access` already sees the menu.

Environment fallback when no enabled row exists:

```properties
digitilius.llm.api-key=${DIGITILIUS_LLM_API_KEY:}
digitilius.llm.base-url=${digitilius_LLM_BASE_URL:https://api.openai.com}
digitilius.llm.chat-model=${digitilius_LLM_MODEL:gpt-4o-mini}
digitilius.llm.embedding-model=${digitilius_EMBEDDING_MODEL:text-embedding-3-small}
```

Default base URLs stored in the form:

| Provider | Base URL |
| --- | --- |
| OpenAI-compatible | `https://api.openai.com` |
| OpenRouter | `https://openrouter.ai/api` |

OpenRouter model ids use the `vendor/model` form, e.g. `openai/gpt-4o-mini`.

Runtime chat and embeddings resolve through `LlmConnectionResolver` /
`LlmConnectionService` and do **not** require the calling user to have entity
permissions.

License: Apache-2.0
