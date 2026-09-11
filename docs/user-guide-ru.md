# Руководство: подключения к LLM

Экран **LLM → LLM connections**. Задаёт, какой endpoint моделей вызывает хост-приложение. После сохранения перезапуск не нужен.

Интерфейс на английском. Поля ниже — как на экране.

Нужна роль **LLM connection manager** (`dllm-llm-connection-manager`) или полный доступ хоста.

---

## Скриншоты (снять и положить в `docs/images/`)

Имена файлов уже стоят в тексте. Снимай админку целиком (меню + контент), без ключа в кадре.

| Файл | Что снять |
| --- | --- |
| `llm-menu.png` | Левое меню: секция **LLM** раскрыта, виден пункт **LLM connections**. |
| `llm-connections-list.png` | Список: колонки Code, Name, Provider, Live, Enabled, Default. Лучше с одной сохранённой строкой, чтобы были чекбоксы и бейдж Live (Up/Down). |
| `llm-connection-detail.png` | Карточка Create/Edit целиком: поля до Price, флаги Enabled/Default, внизу кнопки **OK / Cancel / Test chat / Test embeddings**. API key пустой или `••••`. |
| `llm-connection-provider.png` | Та же карточка, выпадающий **Provider**: пункты **OpenAI-compatible** и **OpenRouter**. |
| `llm-connection-live.png` *(необязательно)* | Список крупно: колонка **Live** с бейджами Up и Down. |
| `llm-connection-test-chat.png` *(необязательно)* | После **Test chat** — уведомление с ответом модели. |

Вставки ниже помечены `<!-- shot:имя.png -->`.

---

## 1. Открыть список

1. Войдите в админку хост-приложения.
2. Меню слева: **LLM → LLM connections**.

<!-- shot:llm-menu.png -->
> **Снять:** `docs/images/llm-menu.png` — меню **LLM** открыто, пункт **LLM connections**.

Таблица:

<!-- shot:llm-connections-list.png -->
> **Снять:** `docs/images/llm-connections-list.png` — список с колонками и, если есть, одной строкой.

| Колонка | Смысл |
| --- | --- |
| **Code** | Стабильный id (`openai-default`). Потом на него могут ссылаться. Не переименовывайте без нужды. |
| **Name** | Подпись в списке. |
| **Provider** | **OpenAI-compatible** или **OpenRouter**. |
| **Live** | **Up** — `GET {baseUrl}/v1/models` принял ключ. **Down** — строка выключена, нет ключа или endpoint не ответил. Проверка при каждом открытии списка. |
| **Enabled** | Выкл = runtime не берёт. |
| **Default** | Строка по умолчанию, когда хост просит «то» подключение. Среди включённых — **ровно одна**. |

---

## 2. Создать подключение

**Create**.

<!-- shot:llm-connection-detail.png -->
> **Снять:** `docs/images/llm-connection-detail.png` — вся форма, кнопки внизу, ключ не читается.

### Имя

| Поле | Что писать |
| --- | --- |
| **Code** | Короткий ascii id: `openai-default`, `openrouter-prod`. |
| **Name** | Человеческое имя: `OpenAI production`. |

### Провайдер и назначение

<!-- shot:llm-connection-provider.png -->
> **Снять:** `docs/images/llm-connection-provider.png` — открытый список **Provider**.

| Поле | Что делает |
| --- | --- |
| **Provider** | **OpenAI-compatible** — OpenAI, Groq, vLLM, LiteLLM и любой совместимый корень. **OpenRouter** — подставляет Base URL `https://openrouter.ai/api`. |
| **Purpose** | **Chat** — только чат. **Embeddings** — только эмбеддинги. **Chat and embeddings** — оба. Лишние поля модели и кнопки теста выключаются. |

Смена провайдера перезапишет **Base URL**, только если поле пустое или ещё стандартное (`https://api.openai.com` / `https://openrouter.ai/api`).

### Endpoint

| Поле | Что писать |
| --- | --- |
| **Base URL** | Корень API **без** `/v1/chat/completions`. OpenAI: `https://api.openai.com`. OpenRouter: `https://openrouter.ai/api`. Свой сервер: например `http://127.0.0.1:8000`. |
| **API key** | Секрет провайдера. В тикеты и скриншоты не класть. |
| **Chat model** | OpenAI: `gpt-4o-mini`. OpenRouter: `openai/gpt-4o-mini` (формат `vendor/model`). |
| **Embedding model** | OpenAI: `text-embedding-3-small`. |
| **Temperature** | Необязательно. |
| **Max tokens** | Необязательно. |
| **Price per 1K tokens** | Необязательно, для учёта. Add-on сам не биллит. |

### Флаги

| Поле | Что делает |
| --- | --- |
| **Enabled** | Должен быть включён, чтобы строка работала и Live имел смысл. |
| **Default** | Эту строку первым возвращает `LlmConnectionResolver`. Новый default снимает флаг с предыдущего. |

---

## 3. Проверить и сохранить

Внизу формы:

1. **Test chat** — короткий промпт, в уведомлении ответ модели.
2. **Test embeddings** — эмбеддинг слова `ok`, в уведомлении длина вектора.

<!-- shot:llm-connection-test-chat.png -->
> **Снять (необязательно):** `docs/images/llm-connection-test-chat.png` — уведомление после Test chat.

Кнопка серая — смените **Purpose**. Ошибка ключа, URL или модели придёт в уведомлении.

**OK** — сохранить. **Cancel** — выйти без записи.

---

## 4. Что берёт хост

Порядок:

1. Включённая строка с **Default**.
2. Нет default и ровно одна включённая — её.
3. Несколько включённых без default — резолвер не угадывает, отметьте одну.
4. Нет включённых строк — свойства окружения:

```properties
digitilius.llm.api-key=
digitilius.llm.base-url=https://api.openai.com
digitilius.llm.chat-model=gpt-4o-mini
digitilius.llm.embedding-model=text-embedding-3-small
```

Сервисы хоста вызывают `LlmConnectionResolver` / `LlmConnectionService`. Пользователям этих сервисов этот экран не нужен.

---

## 5. Типовые схемы

**OpenAI**

- Provider: OpenAI-compatible  
- Base URL: `https://api.openai.com`  
- Chat: `gpt-4o-mini`  
- Embeddings: `text-embedding-3-small`  
- Enabled + Default

**OpenRouter**

- Provider: OpenRouter  
- Base URL: `https://openrouter.ai/api`  
- Chat: например `openai/gpt-4o-mini`  
- Embeddings: id эмбеддинга OpenRouter, если нужны  
- Enabled + Default

**Свой OpenAI-compatible сервер**

- Provider: OpenAI-compatible  
- Base URL: адрес сервера без хвоста `/v1/chat/completions`  
- Модели — как отдаёт сервер

---

## 6. Live = Down

1. **Enabled** включён, ключ сохранён (**OK**), список открыт заново.
2. Base URL — корень, не полный путь completions.
3. Ключ от этого хоста.
4. Хост доступен **с машины, где крутится приложение**.

<!-- shot:llm-connection-live.png -->
> **Снять (необязательно):** `docs/images/llm-connection-live.png` — колонка Live с Up и Down.
