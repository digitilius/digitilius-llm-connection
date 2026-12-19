# Digitilius LLM Connection

[Русская версия](README.ru.md)

Jmix 3 community add-on: store OpenAI-compatible model connections (OpenAI, OpenRouter and compatible gateways) in the database and call chat / embeddings at runtime without restarting the host.

Package prefix and Maven group: `online.digitilius`. License: [Apache License 2.0](LICENSE).

## Compatibility

| Jmix | Add-on |
| --- | --- |
| 3.0.x | 0.1.0 |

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
    implementation 'online.digitilius:llm-connection-starter:0.1.0'
    implementation 'online.digitilius:llm-connection-flowui-starter:0.1.0'
}
```

## Quick start

1. Add the starters above and restart the application.
2. Set an encryption password for stored API keys:

   ```properties
   digitilius.llm.encryption-password=${DIGITILIUS_LLM_ENCRYPTION_PASSWORD:}
   ```

3. Grant the `dllm-llm-connection-manager` resource role to users who manage connections.
4. Open *LLM → LLM connections*, create a connection (provider, base URL, API key, chat / embedding model), mark it *Enabled* and *Default*, and click *Test chat*.
5. Call the model from host code:

   ```java
   LlmConnectionSnapshot snap = resolver.resolveDefault();
   String text = llmConnectionService.chat(snap, userPrompt);
   float[] vector = llmConnectionService.embed(snap, chunk);
   ```

## Spring AI and Jmix AI Tools

The starter auto-configures Spring AI beans backed by the default connection:
`ChatModel` (`call` and `stream`), `EmbeddingModel` and a prototype `ChatClient.Builder`
(when `spring-ai-client-chat` is on the classpath). Each bean backs off if the host defines its own,
for example through a Spring AI model starter. Jmix AI Tools picks them up with no extra code, so its
chat uses the model from the database:

```java
@Autowired ChatClient.Builder chatClientBuilder;

String answer = chatClientBuilder.build().prompt("Hello").call().content();
```

Turn this off with `digitilius.llm.spring-ai.enabled=false`.

## Configuration

If no connection is enabled, the resolver falls back to `digitilius.llm.*` properties:

```properties
digitilius.llm.api-key=${DIGITILIUS_LLM_API_KEY:}
digitilius.llm.encryption-password=${DIGITILIUS_LLM_ENCRYPTION_PASSWORD:}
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

## Building

```bash
./gradlew build
```

Changes are listed in [CHANGELOG.md](CHANGELOG.md).

## License

Copyright 2026 Stanislav Makarov and contributors. Licensed under the [Apache License 2.0](LICENSE); see [NOTICE](NOTICE).
