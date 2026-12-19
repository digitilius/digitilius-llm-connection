# Digitilius LLM Connection

[English version](README.md)

Дополнение для Jmix 3: подключения к OpenAI-совместимым моделям (OpenAI, OpenRouter и совместимые шлюзы) хранятся в базе данных, а чат и эмбеддинги вызываются во время работы приложения без перезапуска.

Префикс пакетов и Maven group: `online.digitilius`. Лицензия: [Apache License 2.0](LICENSE).

## Совместимость

| Jmix | Дополнение |
| --- | --- |
| 3.0.x | 0.1.0 |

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
    implementation 'online.digitilius:llm-connection-starter:0.1.0'
    implementation 'online.digitilius:llm-connection-flowui-starter:0.1.0'
}
```

## Быстрый старт

1. Подключите стартеры и перезапустите приложение.
2. Задайте пароль шифрования для хранимых API-ключей:

   ```properties
   digitilius.llm.encryption-password=${DIGITILIUS_LLM_ENCRYPTION_PASSWORD:}
   ```

3. Выдайте роль `dllm-llm-connection-manager` тем, кто управляет подключениями.
4. Откройте *LLM → LLM connections*, создайте подключение (провайдер, базовый URL, API-ключ, модели чата и эмбеддингов), включите *Enabled* и *Default* и нажмите *Test chat*.
5. Вызовите модель из кода приложения:

   ```java
   LlmConnectionSnapshot snap = resolver.resolveDefault();
   String text = llmConnectionService.chat(snap, userPrompt);
   float[] vector = llmConnectionService.embed(snap, chunk);
   ```

## Spring AI и Jmix AI Tools

Стартер автоматически регистрирует бины Spring AI поверх подключения по умолчанию:
`ChatModel` (`call` и `stream`), `EmbeddingModel` и prototype-бин `ChatClient.Builder`
(если в classpath есть `spring-ai-client-chat`). Каждый бин отключается, если хост объявил свой,
например через model-стартер Spring AI. Jmix AI Tools подхватывает их без дополнительного кода, и его чат
работает через модель из базы:

```java
@Autowired ChatClient.Builder chatClientBuilder;

String answer = chatClientBuilder.build().prompt("Привет").call().content();
```

Отключить: `digitilius.llm.spring-ai.enabled=false`.

## Настройка

Если ни одно подключение не включено, используются свойства `digitilius.llm.*`:

```properties
digitilius.llm.api-key=${DIGITILIUS_LLM_API_KEY:}
digitilius.llm.encryption-password=${DIGITILIUS_LLM_ENCRYPTION_PASSWORD:}
```

Полный список — в [properties.adoc](doc/modules/llm-connection/pages/properties.adoc). Документация (на английском) лежит в [`doc/`](doc/).

## Сборка

```bash
./gradlew build
```

Изменения — в [CHANGELOG.md](CHANGELOG.md).

## Лицензия

Copyright 2026 Stanislav Makarov and contributors. Лицензия [Apache License 2.0](LICENSE), см. [NOTICE](NOTICE).
