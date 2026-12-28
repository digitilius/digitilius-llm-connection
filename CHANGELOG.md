# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project uses
[Semantic Versioning](https://semver.org/).

## [Unreleased]

## [0.2.2] - 2026-12-29

### Changed

- POM developer metadata now names Digitilius; the personal account id, name and email are removed.
- Javadoc jars are published for every module, next to the sources jars.
- README (English and Russian): compatibility table and installation coordinates updated to 0.2.2 (Jmix 3.1.x); the row for the unpublished 0.1.0 on Jmix 3.0.x is removed; trademark disclaimer added; link to the demo application added.
- Removed the internal draft `marketplace/` folder from the repository.

## [0.2.1] - 2026-12-20

### Added

- `LlmStreamChunk`, `LlmClientAdapter.streamWithUsage`, and `LlmConnectionService.streamWithUsage*` overloads for streaming chat text together with token usage (typically on the final chunk) for OpenAI-compatible providers.

## [0.2.0] - 2026-12-20

### Changed

- Built and tested against Jmix 3.1.1 (BOM and Gradle plugin); the release workflow accepts tags with a leading `v` (for example `v0.2.0`).

### Added

- Purpose-aware defaults: `LlmConnectionResolver.resolveDefault(LlmConnectionPurpose)` and purpose-aware `LlmConnectionDefaultListener` so separate default connections for `CHAT` and `EMBEDDING` can coexist in the database.
- Streaming, `systemPrompt`, and token usage: `LlmUsage`, `LlmChatResult`, `LlmClientAdapter.chatWithResult(...)` / `stream(...)`, and convenience overloads on `LlmConnectionService` (`chat`, `chatByCode`, `chatWithResult`, `stream`, `embed`, `embedByCode`).
- Configurable HTTP timeouts and retries via `digitilius.llm.timeout.{connect,read,ping}` and `digitilius.llm.retry.{max-attempts,initial-backoff}`.
- Bounded LRU client caching in `OpenAiCompatibleClientFactory` keyed by effective connection, timeout, and retry configuration.
- Built-in `XAI` (`XaiAdapter`, `https://api.x.ai`) provider preset for xAI Grok.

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
