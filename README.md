# Digitilius LLM Connection

Jmix community add-on: store OpenAI-compatible model connections in the database and call chat / embeddings at runtime without restarting the host.

Package prefix is `online.digitilius`, not `io.jmix`. License: Apache License 2.0.

## Compatibility

| Jmix | Add-on | Starters |
| --- | --- | --- |
| 3.0.x | 0.1.0 | `online.digitilius:llm-connection-starter:0.1.0`<br>`online.digitilius:llm-connection-flowui-starter:0.1.0` |

Until the add-on is in the Jmix BOM, set the version explicitly.

## Installation

```gradle
implementation 'online.digitilius:llm-connection-starter:0.1.0'
implementation 'online.digitilius:llm-connection-flowui-starter:0.1.0'
```

Set `digitilius.llm.encryption-password` (or `DIGITILIUS_LLM_ENCRYPTION_PASSWORD`) before saving an API key. Keys are stored as AES-GCM ciphertext on the connection row.

## Documentation

Sources: [`doc/`](doc/)

| Page | File |
| --- | --- |
| Overview and installation | [index.adoc](doc/modules/llm-connection/pages/index.adoc) |
| Getting started | [getting-started.adoc](doc/modules/llm-connection/pages/getting-started.adoc) |
| User interface | [ui.adoc](doc/modules/llm-connection/pages/ui.adoc) |
| Programmatic API | [programmatic-api.adoc](doc/modules/llm-connection/pages/programmatic-api.adoc) |
| Adapters | [adapters.adoc](doc/modules/llm-connection/pages/adapters.adoc) |
| Application properties | [properties.adoc](doc/modules/llm-connection/pages/properties.adoc) |
| Demo | [demo.adoc](doc/modules/llm-connection/pages/demo.adoc) |

## License

Apache License 2.0
