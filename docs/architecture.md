# How the add-on is built

## Modules

```
llm-connection-core            entity, Liquibase, resolver, service, adapters
llm-connection-starter         Spring Boot auto-config → core @JmixModule
llm-connection-flowui          list/detail, menu, manager role
llm-connection-flowui-starter  auto-config → flowui module
llm-connection-demo            sample host (not published)
```

Host depends on the two starters. Starters `@Import` the `@JmixModule`
configurations. Core scans `online.digitilius.llmconnection`.

## Runtime path

```
UI / host bean
    → LlmConnectionResolver   pick a snapshot (DB or env)
    → LlmConnectionService    purpose check, pick adapter
    → LlmClientAdapter        talk to the vendor
```

`LlmConnection` is the JPA row (`dllm_LlmConnection`, table `LLM_MODEL_CONNECTION`).
`LlmConnectionSnapshot` is an immutable copy used on the call path. The API key
is `@Secret` on the entity.

Resolver uses `UnconstrainedDataManager`: chat/embed from a user without entity
permissions still work. UI edit is a separate role
(`dllm-llm-connection-manager`).

### Resolve order

1. Exactly one enabled row with **Default**.
2. Else exactly one enabled row.
3. Else `digitilius.llm.*` (`LlmConnectionProperties`).
4. Else `LlmConnectionException` (`notConfigured` / `defaultRequired` / `multipleDefaults`).

Also: `resolve(id)`, `resolveByCode(code)` — enabled rows only.

### Service

- `chat` / `embed` / `testChat` / `testEmbed` / `ping`
- Purpose **CHAT** / **EMBEDDING** / **BOTH** must allow the call
- Adapter: first `LlmClientAdapter` whose `supports(provider)` is true

Built-in: `OpenAiCompatibleAdapter` supports **OPENAI_COMPATIBLE** and
**OPENROUTER**. It builds Spring AI `OpenAiChatModel` / `OpenAiEmbeddingModel`
via `OpenAiCompatibleClientFactory`. Ping is `GET /v1/models`.

OpenRouter is the same HTTP dialect; only the default Base URL and model id
shape differ (`openai/gpt-4o-mini`).

## UI

Flow UI list/detail, composite menu **LLM**. List: Live badge, checkbox
renderers, no purpose/model columns. Detail: purpose enables/disables model
fields and test buttons; provider fills a known default Base URL.

## Persistence

Add-on Liquibase: `online/digitilius/llmconnection/liquibase/changelog.xml`.
Host master should `<include>` it (demo and digitilius do).

---

## Writing your own adapter

Host code should call **only** `LlmConnectionResolver` + `LlmConnectionService`.
Do not construct Spring AI clients in the host if you can avoid it
(`OpenAiCompatibleClientFactory` stays public for existing callers).

### 1. New vendor, same OpenAI HTTP

No new adapter. New row, Provider **OpenAI-compatible**, that vendor’s Base URL
and model ids (Groq, vLLM, LiteLLM, …).

### 2. Same providers, different transport (host bean)

Add a `@Component` that implements `LlmClientAdapter` and `supports()` the
provider you want to steal (e.g. OpenRouter + extra headers).

`LlmConnectionService` injects `List<LlmClientAdapter>`. **The first matching
bean wins.** Give your adapter `@Order(Ordered.HIGHEST_PRECEDENCE)` so it
runs before `OpenAiCompatibleAdapter`.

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
        // HttpClient / other SDK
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

Scan the host base package so Spring sees the bean.

### 3. New protocol (Anthropic, Gemini, …)

v1 stores provider as an enum id. You must change the **add-on**:

1. Add a constant to `LlmProvider` with a stable string id (never a label).
2. Add `defaultBaseUrl()` (or `""`) and i18n
   `online.digitilius.llmconnection.entity/LlmProvider.YOUR_ID`.
3. `@Component` `LlmClientAdapter` with `supports(YOUR_ID)`.
4. Implement `chat`, `embed` (throw `LlmConnectionException` if the vendor
   has no embeddings), `ping`.
5. Do not put vendor SDKs into the host if the adapter lives in core — add the
   dependency on `llm-connection-core` or a future `llm-connection-anthropic`
   module.

Until that lands, do not invent a provider id in the database: `fromId` returns
null and the row will not load cleanly.

### 4. Host feature (quiz, search)

```java
LlmConnectionSnapshot snap = resolver.resolveDefault();
// or resolver.resolveByCode("openai-default")
String text = llmConnectionService.chat(snap, userPrompt);
float[] vector = llmConnectionService.embed(snap, chunk);
```

Catch `LlmConnectionException` and read `getCode()` (`notConfigured`,
`chatFailed`, `purposeMismatch`, `adapterMissing`, …).
