# Digitilius LLM Connection

Jmix 3 community add-on: store OpenAI-compatible model connections in the database and call chat / embeddings at runtime without restarting the host.

Package prefix is `online.digitilius`, not `io.jmix`.

## Documentation

Jmix add-on docs are [AsciiDoc + Antora](https://github.com/jmix-framework/jmix-v3-docs): a named module, `index.adoc` with **Overview** / **Add-on Structure** / **Installation**, then topic pages and `partials/nav.adoc` — same pattern as [`ai-tools`](https://github.com/jmix-framework/jmix-docs/tree/release_3/content/modules/ai-tools) and [`notifications`](https://github.com/jmix-framework/jmix-docs/tree/release_3/content/modules/notifications).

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

## Installation

```gradle
implementation 'online.digitilius:llm-connection-starter:0.1.0-SNAPSHOT'
implementation 'online.digitilius:llm-connection-flowui-starter:0.1.0-SNAPSHOT'
```

## License

Apache License 2.0
