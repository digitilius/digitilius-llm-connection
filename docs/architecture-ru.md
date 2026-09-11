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
- Адаптер: первый `LlmClientAdapter` с `supports(provider) == true`

Встроенный: `OpenAiCompatibleAdapter` — **OPENAI_COMPATIBLE** и **OPENROUTER**.
Собирает Spring AI `OpenAiChatModel` / `OpenAiEmbeddingModel` через
`OpenAiCompatibleClientFactory`. Ping — `GET /v1/models`.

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

### 2. Те же провайдеры, другой транспорт (бин хоста)

`@Component` с `LlmClientAdapter`, `supports()` на нужный provider
(например OpenRouter + свои заголовки).

`LlmConnectionService` получает `List<LlmClientAdapter>`. **Побеждает первый
подошедший бин.** Повесьте `@Order(Ordered.HIGHEST_PRECEDENCE)`, чтобы обойти
`OpenAiCompatibleAdapter`.

```java
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class OpenRouterRefererAdapter implements LlmClientAdapter {

    @Override
    public boolean supports(LlmProvider provider) {
        return provider == LlmProvider.OPENROUTER;
    }

    @Override
    public String chat(LlmConnectionSnapshot snapshot, String userText) {
        return "...";
    }

    @Override
    public float[] embed(LlmConnectionSnapshot snapshot, String text) {
        return new float[0];
    }

    @Override
    public boolean ping(LlmConnectionSnapshot snapshot) {
        return false;
    }
}
```

Пакет хоста должен попадать в component scan.

### 3. Новый протокол (Anthropic, Gemini, …)

В v1 провайдер — id enum. Меняется **add-on**:

1. Константа в `LlmProvider` со стабильным строковым id (не подпись).
2. `defaultBaseUrl()` (или `""`) и i18n
   `online.digitilius.llmconnection.entity/LlmProvider.YOUR_ID`.
3. `@Component` `LlmClientAdapter` с `supports(YOUR_ID)`.
4. `chat`, `embed` (если эмбеддингов нет — `LlmConnectionException`), `ping`.
5. SDK вендора — зависимость core или отдельный модуль вроде
   `llm-connection-anthropic`, не хост.

Пока константы нет, не пишите свой id в БД: `fromId` вернёт null, строка
не загрузится нормально.

### 4. Фича хоста (квиз, поиск)

```java
LlmConnectionSnapshot snap = resolver.resolveDefault();
// или resolver.resolveByCode("openai-default")
String text = llmConnectionService.chat(snap, userPrompt);
float[] vector = llmConnectionService.embed(snap, chunk);
```

Ловите `LlmConnectionException`, смотрите `getCode()` (`notConfigured`,
`chatFailed`, `purposeMismatch`, `adapterMissing`, …).
