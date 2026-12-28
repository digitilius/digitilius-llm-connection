# Digitilius LLM Connection

[English version](README.md)

Дополнение для Jmix 3: подключения к OpenAI-совместимым моделям (OpenAI, OpenRouter, xAI Grok и совместимые шлюзы) хранятся в базе данных, а чат, стриминг и эмбеддинги вызываются во время работы приложения без перезапуска.

Префикс пакетов и Maven group: `online.digitilius`. Лицензия: [Apache License 2.0](LICENSE).

## Совместимость

| Дополнение | Jmix | Java |
| --- | --- | --- |
| 0.2.2 | 3.1.x (собрано и протестировано на 3.1.1) | 21 |

## Установка

Артефакты публикуются в GitHub Packages. GitHub Packages требует авторизации даже для публичных пакетов: нужен personal access token с правом `read:packages`.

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
    implementation 'online.digitilius:llm-connection-starter:0.2.2'
    implementation 'online.digitilius:llm-connection-flowui-starter:0.2.2'
}
```

## Быстрый старт

1. Подключите стартеры и перезапустите приложение.
2. Задайте пароль шифрования для хранимых API-ключей:

   ```properties
   digitilius.llm.encryption-password=${DIGITILIUS_LLM_ENCRYPTION_PASSWORD:}
   ```

3. Выдайте роль `dllm-llm-connection-manager` тем, кто управляет подключениями.
4. Откройте *LLM → LLM connections*, создайте подключение (провайдер, базовый URL, API-ключ, модели чата и эмбеддингов), включите *Enabled* и *Default* и нажмите *Test chat*. Можно одновременно отметить отдельное подключение по умолчанию для *Чата* и отдельное для *Эмбеддингов* (либо одно общее *Чат и эмбеддинги*).
5. Вызовите модель из кода приложения:

   ```java
   String text = llmConnectionService.chat(userPrompt);
   LlmChatResult result = llmConnectionService.chatWithResult(systemPrompt, userPrompt);
   Flux<String> chunks = llmConnectionService.stream(systemPrompt, userPrompt);
   Flux<LlmStreamChunk> streamWithUsage = llmConnectionService.streamWithUsage(systemPrompt, userPrompt);
   float[] vector = llmConnectionService.embed(chunk);
   ```

   В `streamWithUsage` счётчики токенов обычно приходят в последнем чанке (часто с пустым текстом).

   Также доступны перегрузки по `UUID`, `code` (`chatByCode`, `chatWithResultByCode`, `streamByCode`, `streamWithUsageByCode`, `embedByCode`) и по явному `LlmConnectionSnapshot` из `LlmConnectionResolver`.

## Spring AI и Jmix AI Tools

Стартер автоматически регистрирует бины Spring AI поверх подключений по умолчанию с учётом назначения:
`ChatModel` (`call` и `stream`, через `resolveDefault(CHAT)`), `EmbeddingModel` (через `resolveDefault(EMBEDDING)`) и prototype-бин `ChatClient.Builder`
(если в classpath есть `spring-ai-client-chat`). Собранные клиенты кэшируются в ограниченном LRU-кэше по эффективным параметрам подключения. Каждый бин отключается, если хост объявил свой,
например через model-стартер Spring AI. Jmix AI Tools подхватывает их без дополнительного кода, и его чат
работает через модель из базы:

```java
@Autowired ChatClient.Builder chatClientBuilder;

String answer = chatClientBuilder.build().prompt("Привет").call().content();
```

Отключить: `digitilius.llm.spring-ai.enabled=false`.

## Настройка

Если подходящее подключение не включено, используются свойства `digitilius.llm.*`. Таймауты и повторы при временных ошибках (429 / 5xx / сеть) также настраиваются через свойства:

```properties
digitilius.llm.api-key=${DIGITILIUS_LLM_API_KEY:}
digitilius.llm.encryption-password=${DIGITILIUS_LLM_ENCRYPTION_PASSWORD:}
digitilius.llm.timeout.connect=10s
digitilius.llm.timeout.read=60s
digitilius.llm.timeout.ping=4s
digitilius.llm.retry.max-attempts=2
digitilius.llm.retry.initial-backoff=500ms
```

Полный список — в [properties.adoc](doc/modules/llm-connection/pages/properties.adoc). Документация (на английском) лежит в [`doc/`](doc/).

## Демо-приложение

См. **[digitilius/jmix-addons-demo](https://github.com/digitilius/jmix-addons-demo)** — готовое демонстрационное приложение на базе Jmix 3.1.1 Petclinic, объединяющее `jmix-notify` (все 5 каналов: In-app, Email/Mailpit, Telegram, Slack, Max), `jmix-sse` и `digitilius-llm-connection`.

## Сборка

```bash
./gradlew build
```

Изменения — в [CHANGELOG.md](CHANGELOG.md).

## Лицензия

Copyright 2026 Stanislav Makarov and contributors. Лицензия [Apache License 2.0](LICENSE), см. [NOTICE](NOTICE).

Независимое community-дополнение, не связанное с Haulmont или проектом Jmix, не одобренное и не спонсируемое ими.
