# Digitilius LLM Connection

Jmix 3 add-on: store OpenAI-compatible model connections in the database and
call chat / embeddings at runtime without restarting the host application.

Not an official Jmix add-on. Package prefix is `online.digitilius`, not `io.jmix`.

## Modules

- `llm-connection-starter` — entity, resolver, chat/embed client
- `llm-connection-flowui-starter` — list/detail UI and menu

## Host application

```gradle
implementation 'online.digitilius:llm-connection-starter:0.1.0-SNAPSHOT'
implementation 'online.digitilius:llm-connection-flowui-starter:0.1.0-SNAPSHOT'
```

If the table is empty, the resolver falls back to environment properties:

```properties
digitilius.llm.api-key=${DIGITILIUS_LLM_API_KEY:}
digitilius.llm.base-url=${digitilius_LLM_BASE_URL:https://api.openai.com}
digitilius.llm.chat-model=${digitilius_LLM_MODEL:gpt-4o-mini}
digitilius.llm.embedding-model=${digitilius_EMBEDDING_MODEL:text-embedding-3-small}
```

v1 is scoped to what digitilius needs: one OpenAI-compatible provider, chat,
embeddings, default connection, and a test call from the UI.

License: Apache-2.0
