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
- Adapter: `LlmProviderRegistry.require(providerId)` — first bean with that
  `providerId()`

Built-in: `OpenAiCompatibleAdapter` (`OPENAI_COMPATIBLE`) and `OpenRouterAdapter`
(`OPENROUTER`). Both use Spring AI via `OpenAiCompatibleClientFactory`.
Ping is `GET /v1/models`. Provider is a **string id**, not an enum.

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

### 2. Same OpenAI HTTP, extra headers (host bean)

Override a built-in id with `@Order(Ordered.HIGHEST_PRECEDENCE)` and the same
`providerId()`. The first bean for that id wins.

### 3. New protocol (Anthropic, Gemini, …)

**Do not touch an enum.** Add a `@Component` `LlmClientAdapter` in the **host**
(or a small extra module):

1. `providerId()` — stable ascii id, e.g. `ANTHROPIC`. Stored in `PROVIDER`.
2. `defaultBaseUrl()` — filled when the user picks this provider.
3. `captionKey()` — optional; default
   `online.digitilius.llmconnection.entity/LlmProvider.{id}`.
   Add that key to the host `messages_*.properties`.
4. `chat`, `embed` (throw `LlmConnectionException` if the vendor has no
   embeddings), `ping`.

The combo box lists every adapter Spring sees. No add-on rebuild.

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

Scan the host base package. Built-in ids live in `LlmProviders` as constants
only (`OPENAI_COMPATIBLE`, `OPENROUTER`).

### 4. Host feature (quiz, search)

```java
LlmConnectionSnapshot snap = resolver.resolveDefault();
// or resolver.resolveByCode("openai-default")
String text = llmConnectionService.chat(snap, userPrompt);
float[] vector = llmConnectionService.embed(snap, chunk);
```

Catch `LlmConnectionException` and read `getCode()` (`notConfigured`,
`chatFailed`, `purposeMismatch`, `adapterMissing`, …).
