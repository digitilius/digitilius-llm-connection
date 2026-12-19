# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org/).

## [0.1.0] - 2026-12-19

### Added

- `LlmConnection` entity with Liquibase changelog: OpenAI-compatible and OpenRouter connections stored in the database.
- Runtime resolver and `LlmConnectionService` for chat and embeddings without restarting the host.
- API keys encrypted with AES-GCM (`digitilius.llm.encryption-password`).
- Fallback to `digitilius.llm.*` application properties when no connection is enabled.
- Flow UI list and detail views, *LLM* menu, `dllm-llm-connection-manager` resource role, *Test chat* and *Live* status.
- Auto-configured Spring AI `ChatModel`, `EmbeddingModel` and `ChatClient.Builder` backed by the default connection (`ResolvingChatModel`, `ResolvingEmbeddingModel`), so Jmix AI Tools works out of the box; disable with `digitilius.llm.spring-ai.enabled=false`.
- Demo application with Jmix AI Tools, without glue code of its own.

### Security

- The API key is write-only in the UI: loading a connection never decrypts it, the plaintext is produced only when a snapshot is resolved, and `LlmConnectionSnapshot.toString()` masks it.
- Error messages from *Test chat* / *Test embeddings* show the root cause with API keys masked.
- Antora documentation in `doc/`, CI and GitHub Packages publishing.
