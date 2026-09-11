# User guide: LLM connections

Screen **LLM → LLM connections**. This is where the host application learns which model endpoint to call. A save is enough; no restart.

UI labels below match the English admin screens.

You need **LLM connection manager** (`dllm-llm-connection-manager`) or the host’s full-access role.

---

## Screenshots (take and drop into `docs/images/`)

Filenames are already referenced below. Capture the full admin chrome (menu + content). Never show a readable API key.

| File | What to shoot |
| --- | --- |
| `llm-menu.png` | Left menu: **LLM** expanded, **LLM connections** visible. |
| `llm-connections-list.png` | List columns Code, Name, Provider, Live, Enabled, Default. Prefer one saved row so checkboxes and the Live badge show. |
| `llm-connection-detail.png` | Full Create/Edit form through Price, Enabled/Default, and **OK / Cancel / Test chat / Test embeddings** at the bottom. API key empty or `••••`. |
| `llm-connection-provider.png` | Same form, **Provider** open: **OpenAI-compatible** and **OpenRouter**. |
| `llm-connection-live.png` *(optional)* | List cropped on **Live** with Up and Down badges. |
| `llm-connection-test-chat.png` *(optional)* | Notification after **Test chat**. |

Placeholders in the text are marked `<!-- shot:filename.png -->`.

---

## 1. Open the list

1. Sign in to the host admin UI.
2. Side menu: **LLM → LLM connections**.

<!-- shot:llm-menu.png -->
> **Shoot:** `docs/images/llm-menu.png` — **LLM** open, **LLM connections** visible.

The grid:

<!-- shot:llm-connections-list.png -->
> **Shoot:** `docs/images/llm-connections-list.png` — list with columns, one row if you have one.

| Column | Meaning |
| --- | --- |
| **Code** | Stable id (`openai-default`). Other records may reference it later. Do not rename casually. |
| **Name** | Label in this list. |
| **Provider** | **OpenAI-compatible** or **OpenRouter**. |
| **Live** | **Up** — `GET {baseUrl}/v1/models` accepted the key. **Down** — disabled, missing key, or the endpoint did not answer. Rechecked every time you open the list. |
| **Enabled** | Off = unused at runtime. |
| **Default** | The row the host uses when it asks for “the” connection. Keep **exactly one** default among enabled rows. |

---

## 2. Create a connection

**Create**.

<!-- shot:llm-connection-detail.png -->
> **Shoot:** `docs/images/llm-connection-detail.png` — full form, actions at the bottom, key not readable.

### Identity

| Field | What to enter |
| --- | --- |
| **Code** | Short ascii id: `openai-default`, `openrouter-prod`. |
| **Name** | Human label: `OpenAI production`. |

### Provider and purpose

<!-- shot:llm-connection-provider.png -->
> **Shoot:** `docs/images/llm-connection-provider.png` — **Provider** dropdown open.

| Field | What it does |
| --- | --- |
| **Provider** | **OpenAI-compatible** — OpenAI, Groq, vLLM, LiteLLM, or any compatible root. **OpenRouter** — sets Base URL to `https://openrouter.ai/api`. |
| **Purpose** | **Chat** — chat only. **Embeddings** — embeddings only. **Chat and embeddings** — both. Unused model fields and test buttons turn off. |

Changing provider overwrites **Base URL** only if it is empty or still a known default (`https://api.openai.com` / `https://openrouter.ai/api`).

### Endpoint

| Field | What to enter |
| --- | --- |
| **Base URL** | API root **without** `/v1/chat/completions`. OpenAI: `https://api.openai.com`. OpenRouter: `https://openrouter.ai/api`. Local server: e.g. `http://127.0.0.1:8000`. |
| **API key** | Provider secret. Keep it out of tickets and screenshots. |
| **Chat model** | OpenAI: `gpt-4o-mini`. OpenRouter: `openai/gpt-4o-mini` (`vendor/model`). |
| **Embedding model** | OpenAI: `text-embedding-3-small`. |
| **Temperature** | Optional. |
| **Max tokens** | Optional. |
| **Price per 1K tokens** | Optional, for your notes. The add-on does not bill. |

### Flags

| Field | What it does |
| --- | --- |
| **Enabled** | Must be on for runtime use and a meaningful Live check. |
| **Default** | The row `LlmConnectionResolver` returns first. Saving a new default clears the previous one. |

---

## 3. Test and save

Bottom of the form:

1. **Test chat** — short prompt; the notification shows the model reply.
2. **Test embeddings** — embeds `ok`; the notification shows vector length.

<!-- shot:llm-connection-test-chat.png -->
> **Shoot (optional):** `docs/images/llm-connection-test-chat.png` — Test chat notification.

If a button is disabled, change **Purpose**. Key, URL, or model errors appear in the notification.

**OK** saves. **Cancel** leaves without writing.

---

## 4. What the host uses

Order:

1. The enabled row marked **Default**.
2. No default and exactly one enabled row — that row.
3. Several enabled rows and no default — the resolver will not guess; mark one.
4. Nothing enabled — environment:

```properties
digitilius.llm.api-key=
digitilius.llm.base-url=https://api.openai.com
digitilius.llm.chat-model=gpt-4o-mini
digitilius.llm.embedding-model=text-embedding-3-small
```

Host services call `LlmConnectionResolver` / `LlmConnectionService`. End users of those services do not need this screen.

---

## 5. Typical setups

**OpenAI**

- Provider: OpenAI-compatible  
- Base URL: `https://api.openai.com`  
- Chat: `gpt-4o-mini`  
- Embeddings: `text-embedding-3-small`  
- Enabled + Default

**OpenRouter**

- Provider: OpenRouter  
- Base URL: `https://openrouter.ai/api`  
- Chat: e.g. `openai/gpt-4o-mini`  
- Embeddings: an OpenRouter embedding id if you need them  
- Enabled + Default

**Your OpenAI-compatible server**

- Provider: OpenAI-compatible  
- Base URL: server root, no `/v1/chat/completions` suffix  
- Model ids as that server exposes them

---

## 6. Live is Down

1. **Enabled** is on, the key is saved (**OK**), and you reopened the list.
2. Base URL is the root, not the full completions path.
3. The key belongs to that host.
4. The host is reachable **from the machine running the application**.

<!-- shot:llm-connection-live.png -->
> **Shoot (optional):** `docs/images/llm-connection-live.png` — Live column with Up and Down.
