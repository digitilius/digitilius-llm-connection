# Digitilius LLM Connection

[Русская версия](README.ru.md)

Jmix 3 community add-on: store OpenAI-compatible model connections (OpenAI, OpenRouter, xAI Grok and compatible gateways) in the database and call chat, streaming, and embeddings at runtime without restarting the host.

Package prefix and Maven group: `online.digitilius`. License: [Apache License 2.0](LICENSE).

## Compatibility

| Add-on | Jmix | Java |
| --- | --- | --- |
| 0.2.1 | 3.1.x (built and tested against 3.1.1) | 21 |

## Installation

Artifacts are published to GitHub Packages. GitHub Packages requires authentication even for public packages: use a personal access token with the `read:packages` scope.

```gradle
repositories {
    maven {
        url = 'https://maven.pkg.github.com/digitilius/digitilius-llm-connection'
        credentials {
            username = project.findProperty('gpr.user') ?: System.getenv('GITHUB_USERNAME')
            password = project.findProperty('gpr.key') ?: System.getenv('GITHUB_TOKEN')
        }
    }
}

dependencies {
    implementation 'online.digitilius:llm-connection-starter:0.2.1'
    implementation 'online.digitilius:llm-connection-flowui-starter:0.2.1'
}
```

## Quick start

1. Add the starters above and restart the application.
2. Set an encryption password for stored API keys:

   ```properties
   digitilius.llm.encryption-password=${DIGITILIUS_LLM_ENCRYPTION_PASSWORD:}
   ```

3. Grant the `dllm-llm-connection-manager` resource role to users who manage connections.
4. Open *LLM → LLM connections*, create a connection (provider, base URL, API key, chat / embedding model), mark it *Enabled* and *Default*, and click *Test chat*. You can mark separate defaults for *Chat* and *Embeddings* at the same time (or a single *Chat and embeddings* default).
5. Call the model from host code:

   ```java
   String text = llmConnectionService.chat(userPrompt);
   LlmChatResult result = llmConnectionService.chatWithResult(systemPrompt, userPrompt);
   Flux<String> chunks = llmConnectionService.stream(systemPrompt, userPrompt);
   Flux<LlmStreamChunk> streamWithUsage = llmConnectionService.streamWithUsage(systemPrompt, userPrompt);
   float[] vector = llmConnectionService.embed(chunk);
   ```

   With `streamWithUsage`, token counts are usually on the last chunk (often with empty text).

   Explicit snapshot / `id` / `code` overloads are also available (e.g. `chatByCode`, `chatWithResultByCode`, `streamByCode`, `streamWithUsageByCode`, `embedByCode`, or passing an `LlmConnectionSnapshot` from `LlmConnectionResolver`).

## Spring AI and Jmix AI Tools

The starter auto-configures Spring AI beans backed by the purpose-specific default connections:
`ChatModel` (`call` and `stream`, using `resolveDefault(CHAT)`), `EmbeddingModel` (using `resolveDefault(EMBEDDING)`) and a prototype `ChatClient.Builder`
(when `spring-ai-client-chat` is on the classpath). Built clients are cached in bounded LRU pools keyed by effective settings. Each bean backs off if the host defines its own,
for example through a Spring AI model starter. Jmix AI Tools picks them up with no extra code, so its
chat uses the model from the database:

```java
@Autowired ChatClient.Builder chatClientBuilder;

String answer = chatClientBuilder.build().prompt("Hello").call().content();
```

Turn this off with `digitilius.llm.spring-ai.enabled=false`.

## Configuration

If no eligible connection is enabled, the resolver falls back to `digitilius.llm.*` properties. HTTP timeouts and retries are also configured through properties:

```properties
digitilius.llm.api-key=${DIGITILIUS_LLM_API_KEY:}
digitilius.llm.encryption-password=${DIGITILIUS_LLM_ENCRYPTION_PASSWORD:}
digitilius.llm.timeout.connect=10s
digitilius.llm.timeout.read=60s
digitilius.llm.timeout.ping=4s
digitilius.llm.retry.max-attempts=2
digitilius.llm.retry.initial-backoff=500ms
```

See [properties.adoc](doc/modules/llm-connection/pages/properties.adoc) for the full list.

## Documentation

| Page | File |
| --- | --- |
| Overview and installation | [index.adoc](doc/modules/llm-connection/pages/index.adoc) |
| Getting started | [getting-started.adoc](doc/modules/llm-connection/pages/getting-started.adoc) |
| User interface | [ui.adoc](doc/modules/llm-connection/pages/ui.adoc) |
| Programmatic API | [programmatic-api.adoc](doc/modules/llm-connection/pages/programmatic-api.adoc) |
| Adapters | [adapters.adoc](doc/modules/llm-connection/pages/adapters.adoc) |
| Application properties | [properties.adoc](doc/modules/llm-connection/pages/properties.adoc) |
| Demo | [demo.adoc](doc/modules/llm-connection/pages/demo.adoc) |

## Demo Application

See **[digitilius/jmix-addons-demo](https://github.com/digitilius/jmix-addons-demo)** — a complete Jmix 3.1.1 Petclinic showcase integrating `jmix-notify` (all 5 channels: In-app, Email/Mailpit, Telegram, Slack, Max), `jmix-sse`, and `digitilius-llm-connection` together in one runnable application.

## Building

```bash
./gradlew build
```

Changes are listed in [CHANGELOG.md](CHANGELOG.md).

## License

Copyright 2026 Stanislav Makarov and contributors. Licensed under the [Apache License 2.0](LICENSE); see [NOTICE](NOTICE).

Independent community add-on, not affiliated with, endorsed by, or sponsored by Haulmont or the Jmix project.
