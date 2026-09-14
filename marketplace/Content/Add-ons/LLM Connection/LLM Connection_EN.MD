# LLM Connection

## OVERVIEW

Stores OpenAI-compatible model connections in the database and lets a Jmix host call chat and embeddings at runtime without a restart. API keys live on the connection row (AES-GCM) rather than in Spring AI auto-configuration.

Starters:

* `online.digitilius:llm-connection-starter` — entity, Liquibase, resolver, adapters
* `online.digitilius:llm-connection-flowui-starter` — list/detail views, LLM menu, manager role

Tags: LLM, AI, OpenAI, OpenRouter
