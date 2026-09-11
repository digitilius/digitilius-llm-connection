# Demo scenarios

The demo is a thin Jmix 3 host (`llm-connection-demo`, HSQL, port **8084**).
It does not generate quizzes. It shows that a host can **configure** a connection
and **call** chat / embeddings through the add-on.

```bash
export DIGITILIUS_LLM_API_KEY=sk-...
./gradlew :llm-connection-demo:bootRun
```

Sign in: `admin` / `admin`.

---

## What you should see working

| Screen | Proof |
| --- | --- |
| **Ask the model** | Prompt in, model text out. Uses `LlmConnectionResolver.resolveDefault()` + `LlmConnectionService.chat`. |
| **LLM connections → Test chat** | Same stack, short fixed prompt. Notification with the reply. |
| **LLM connections → Test embeddings** | `LlmConnectionService.embed`. Notification with vector **length** (not the numbers). |
| **Live** | `GET {baseUrl}/v1/models` with the stored key. **Up** / **Down** on list open. |

Embeddings in the demo are only a **health check**. A real host uses the vector
for similarity (search, “this draft already exists”). The add-on does not store
or compare vectors.

---

## Scenario 1 — Environment only (no row)

1. Do not create a connection, or leave all rows disabled.
2. Set `DIGITILIUS_LLM_API_KEY` and start the app.
3. Open **Ask the model**, type `Reply with the word ok.`, click **Ask**.

Expected: a short reply. Resolver fell back to `digitilius.llm.*`.
The list stays empty. Live is not shown for env.

Without the env key, Ask shows `notConfigured`.

---

## Scenario 2 — Saved OpenAI-compatible connection

1. **LLM → LLM connections → Create**.
2. Code `openai-default`, Provider **OpenAI-compatible**, Purpose **Chat and embeddings**.
3. Base URL `https://api.openai.com`, paste the API key.
4. Chat `gpt-4o-mini`, embeddings `text-embedding-3-small`.
5. Enabled + Default. **Test chat**, then **OK**.
6. Reopen the list: **Live** should be **Up**.
7. **Ask the model** with any prompt.

Expected: Test and Ask both talk to that row, not env.

---

## Scenario 3 — OpenRouter

Same as 2, but Provider **OpenRouter** (Base URL becomes `https://openrouter.ai/api`).
Chat model like `openai/gpt-4o-mini`. Key from [openrouter.ai](https://openrouter.ai).

Expected: Test chat / Ask work. Live hits OpenRouter `/v1/models`.

---

## Scenario 4 — Purpose gates the API

1. Edit the row, Purpose **Chat**. Embedding field and **Test embeddings** disable.
2. Purpose **Embeddings**: chat field and **Test chat** / **Ask** fail or stay disabled on the form.
3. Purpose **Chat and embeddings**: both tests work.

Ask always needs a chat-capable default.

---

## Scenario 5 — Why embeddings exist

Host pattern (not built into the demo UI):

```java
float[] query = llmConnectionService.embed(resolver.resolveDefault(), userQuery);
float[] doc = llmConnectionService.embed(resolver.resolveDefault(), documentText);
// cosine(query, doc) in the host
```

In the demo you only prove the wire: **Test embeddings** returns a length
(e.g. 1536 for `text-embedding-3-small`).

---

## Scenario 6 — Default vs several rows

1. Two enabled connections, none marked Default → Ask / resolve throws `defaultRequired`.
2. Mark exactly one Default → that snapshot is used.
3. Disable the default, leave one enabled row → that single row is used.

---

## Scenario 7 — Live is Down

Typical causes: row disabled, key not saved, wrong Base URL (full `/v1/chat/completions` path), key for another host, endpoint unreachable from the demo JVM.
