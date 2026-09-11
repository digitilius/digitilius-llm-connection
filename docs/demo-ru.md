# Сценарии демо

Демо — тонкий хост Jmix 3 (`llm-connection-demo`, HSQL, порт **8084**).
Квизы не генерирует. Показывает, что хост умеет **настроить** подключение и
**вызвать** чат / эмбеддинги через add-on.

```bash
export DIGITILIUS_LLM_API_KEY=sk-...
./gradlew :llm-connection-demo:bootRun
```

Вход: `admin` / `admin`.

---

## Где видно, что живое

| Экран | Доказательство |
| --- | --- |
| **Ask the model / Спросить модель** | Промпт → текст модели. `LlmConnectionResolver.resolveDefault()` + `LlmConnectionService.chat`. |
| **Test chat** | Тот же стек, короткий фиксированный промпт. Ответ в уведомлении. |
| **Test embeddings** | `LlmConnectionService.embed`. В уведомлении **длина** вектора, не сами числа. |
| **Live** | `GET {baseUrl}/v1/models` с ключом из строки. **Up / Down** при открытии списка. |

Эмбеддинги в демо — только **проверка провода**. Настоящий хост кладёт вектор
в поиск / «такой черновик уже есть». Add-on векторы не хранит и не сравнивает.

---

## Сценарий 1 — Только окружение (без строки)

1. Не создавайте подключение или выключите все.
2. Задайте `DIGITILIUS_LLM_API_KEY` и запустите приложение.
3. **Ask the model**, текст `Reply with the word ok.`, **Ask**.

Ожидание: короткий ответ. Резолвер взял `digitilius.llm.*`.
Список пустой, Live для env нет.

Без ключа в env Ask покажет `notConfigured`.

---

## Сценарий 2 — Строка OpenAI-compatible

1. **LLM → LLM connections → Create**.
2. Code `openai-default`, Provider **OpenAI-compatible**, Purpose **Chat and embeddings**.
3. Base URL `https://api.openai.com`, ключ.
4. Chat `gpt-4o-mini`, embeddings `text-embedding-3-small`.
5. Enabled + Default. **Test chat**, затем **OK**.
6. Список: **Live = Up**.
7. **Ask the model** с любым промптом.

Ожидание: Test и Ask идут в эту строку, не в env.

---

## Сценарий 3 — OpenRouter

Как 2, но Provider **OpenRouter** (Base URL `https://openrouter.ai/api`).
Чат вида `openai/gpt-4o-mini`. Ключ с [openrouter.ai](https://openrouter.ai).

Ожидание: Test chat / Ask работают. Live бьёт в `/v1/models` OpenRouter.

---

## Сценарий 4 — Purpose режет API

1. Purpose **Chat** — поле эмбеддинга и **Test embeddings** гаснут.
2. Purpose **Embeddings** — чат и **Test chat** на форме гаснут; Ask на default без чата упадёт.
3. **Chat and embeddings** — оба теста живые.

Ask всегда требует default с чатом.

---

## Сценарий 5 — Зачем эмбеддинги

Паттерн хоста (в демо UI этого нет):

```java
float[] query = llmConnectionService.embed(resolver.resolveDefault(), userQuery);
float[] doc = llmConnectionService.embed(resolver.resolveDefault(), documentText);
// cosine(query, doc) уже в хосте
```

В демо только провод: **Test embeddings** возвращает длину
(например 1536 у `text-embedding-3-small`).

---

## Сценарий 6 — Default и несколько строк

1. Две включённые, ни одной Default → Ask / resolve: `defaultRequired`.
2. Ровно одна Default → берётся она.
3. Default выключен, осталась одна enabled → берётся она.

---

## Сценарий 7 — Live = Down

Строка выключена, ключ не сохранён, Base URL с хвостом `/v1/chat/completions`, ключ от другого хоста, endpoint недоступен с JVM демо.
