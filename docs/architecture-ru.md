# Как устроен add-on

## Модули

```
llm-connection-core            сущность, Liquibase, резолвер, сервис, адаптеры
llm-connection-starter         Boot auto-config → @JmixModule ядра
llm-connection-flowui          список/карточка, меню, роль менеджера
llm-connection-flowui-starter  auto-config → flowui-модуль
llm-connection-demo            образец хоста (не публикуется)
```

Хост тянет два starter. Они `@Import` конфигурации с `@JmixModule`.
Ядро сканирует `online.digitilius.llmconnection`.

## Вызов в рантайме

```
UI / бин хоста
    → LlmConnectionResolver   снимок (БД или env)
    → LlmConnectionService    purpose, выбор адаптера
    → LlmClientAdapter        разговор с вендором
```

`LlmConnection` — JPA (`dllm_LlmConnection`, таблица `LLM_MODEL_CONNECTION`).
`LlmConnectionSnapshot` — неизменяемая копия на время вызова. Ключ на сущности
с `@Secret`.

Резолвер ходит в `UnconstrainedDataManager`: чат/эмбед с пользователя без прав
на сущность всё равно работают. Редактор UI — отдельная роль
`dllm-llm-connection-manager`.

### Порядок resolve

1. Ровно одна включённая с **Default**.
2. Иначе ровно одна включённая.
3. Иначе `digitilius.llm.*` (`LlmConnectionProperties`).
4. Иначе `LlmConnectionException` (`notConfigured` / `defaultRequired` / `multipleDefaults`).

Ещё: `resolve(id)`, `resolveByCode(code)` — только enabled.

### Сервис

- `chat` / `embed` / `testChat` / `testEmbed` / `ping`
- Purpose **CHAT** / **EMBEDDING** / **BOTH** должен разрешать вызов
- Адаптер: `LlmProviderRegistry.require(providerId)` — первый бин с этим
  `providerId()`

Встроенные: `OpenAiCompatibleAdapter` (`OPENAI_COMPATIBLE`) и `OpenRouterAdapter`
(`OPENROUTER`). Оба через Spring AI / `OpenAiCompatibleClientFactory`.
Ping — `GET /v1/models`. Провайдер — **строковый id**, не enum.

OpenRouter — тот же HTTP; отличаются default Base URL и вид id модели
(`openai/gpt-4o-mini`).

## UI

Flow UI список/карточка, составное меню **LLM**. Список: Live, чекбоксы, без
колонок purpose/моделей. Карточка: purpose гасит поля и тесты; провайдер
подставляет известный Base URL.

## Персистентность

Liquibase add-on: `online/digitilius/llmconnection/liquibase/changelog.xml`.
Хост делает `<include>` (демо и digitilius так и живут).

---

## Свои адаптеры

Хост вызывает **только** `LlmConnectionResolver` и `LlmConnectionService`.
Клиенты Spring AI в хосте не нужны
(`OpenAiCompatibleClientFactory` оставлен публичным для старых вызовов).

### 1. Новый вендор, тот же OpenAI HTTP

Новый адаптер не нужен. Строка, Provider **OpenAI-compatible**, чужой Base URL
и id моделей (Groq, vLLM, LiteLLM, …).

### 2. Тот же OpenAI HTTP, свои заголовки (бин хоста)

Перекройте встроенный id: тот же `providerId()`,
`@Order(Ordered.HIGHEST_PRECEDENCE)`. Побеждает первый бин с этим id.

### 3. Новый протокол (Anthropic, Gemini, …)

**Enum не трогать.** `@Component` `LlmClientAdapter` в **хосте** (или тонком
модуле):

1. `providerId()` — стабильный ascii, например `ANTHROPIC`. Пишется в `PROVIDER`.
2. `defaultBaseUrl()` — подставится при выборе в комбобоксе.
3. `captionKey()` — по желанию; иначе
   `online.digitilius.llmconnection.entity/LlmProvider.{id}`.
   Ключ добавьте в `messages_*.properties` хоста.
4. `chat`, `embed` (нет эмбеддингов — `LlmConnectionException`), `ping`.

Комбобокс собирает все адаптеры из Spring. Пересобирать add-on не нужно.

```java
@Component
public class AnthropicAdapter implements LlmClientAdapter {

    @Override
    public String providerId() {
        return "ANTHROPIC";
    }

    @Override
    public String defaultBaseUrl() {
        return "https://api.anthropic.com";
    }

    @Override
    public String chat(LlmConnectionSnapshot snapshot, String userText) {
        return "...";
    }

    @Override
    public float[] embed(LlmConnectionSnapshot snapshot, String text) {
        throw new LlmConnectionException("embedUnsupported", "Anthropic has no embeddings here");
    }

    @Override
    public boolean ping(LlmConnectionSnapshot snapshot) {
        return false;
    }
}
```

Пакет хоста — в component scan. Встроенные id — только константы в
`LlmProviders` (`OPENAI_COMPATIBLE`, `OPENROUTER`).

### 4. Фича хоста (квиз, поиск)

```java
LlmConnectionSnapshot snap = resolver.resolveDefault();
// или resolver.resolveByCode("openai-default")
String text = llmConnectionService.chat(snap, userPrompt);
float[] vector = llmConnectionService.embed(snap, chunk);
```

Ловите `LlmConnectionException`, смотрите `getCode()` (`notConfigured`,
`chatFailed`, `purposeMismatch`, `adapterMissing`, …).
