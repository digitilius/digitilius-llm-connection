// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.LlmConnectionException;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.lang.Nullable;
import reactor.core.publisher.Flux;

/**
 * Protocol adapter for one LLM provider id. Declare a Spring bean to add a provider.
 */
public interface LlmClientAdapter {

    String providerId();

    default String defaultBaseUrl() {
        return "";
    }

    default String captionKey() {
        return "online.digitilius.llmconnection.entity/LlmProvider." + providerId();
    }

    String chat(LlmConnectionSnapshot snapshot, String userText);

    /**
     * Executes a chat call with an optional system prompt and returns content together with token usage.
     */
    default LlmChatResult chatWithResult(LlmConnectionSnapshot snapshot,
                                         @Nullable String systemPrompt,
                                         String userPrompt) {
        String effectivePrompt = (systemPrompt == null || systemPrompt.isBlank())
                ? userPrompt
                : systemPrompt + "\n\n" + userPrompt;
        String content = chat(snapshot, effectivePrompt);
        return new LlmChatResult(content, LlmUsage.EMPTY, snapshot.chatModel(), snapshot.code());
    }

    /**
     * Streams chat response text chunks with an optional system prompt.
     */
    default Flux<String> stream(LlmConnectionSnapshot snapshot,
                                @Nullable String systemPrompt,
                                String userPrompt) {
        return Flux.defer(() -> Flux.just(chatWithResult(snapshot, systemPrompt, userPrompt).content()));
    }

    /**
     * Streams chat response chunks with optional per-chunk token usage and model id.
     * <p>
     * Emission rules are defined on {@link LlmStreamChunk}. The default implementation maps
     * {@link #stream} text deltas to chunks with empty usage; OpenAI-compatible adapters override
     * this to request streaming usage from the provider.
     */
    default Flux<LlmStreamChunk> streamWithUsage(LlmConnectionSnapshot snapshot,
                                                 @Nullable String systemPrompt,
                                                 String userPrompt) {
        return Flux.defer(() -> stream(snapshot, systemPrompt, userPrompt)
                .map(text -> new LlmStreamChunk(text, null, null)));
    }

    float[] embed(LlmConnectionSnapshot snapshot, String text);

    boolean ping(LlmConnectionSnapshot snapshot);

    /**
     * Spring AI chat model for the snapshot. Used by the auto-configured {@code ChatModel} bean.
     */
    default ChatModel chatModel(LlmConnectionSnapshot snapshot) {
        throw new LlmConnectionException("chatModelUnsupported",
                "Provider " + providerId() + " does not expose a Spring AI ChatModel");
    }

    /**
     * Spring AI embedding model for the snapshot. Used by the auto-configured {@code EmbeddingModel} bean.
     */
    default EmbeddingModel embeddingModel(LlmConnectionSnapshot snapshot) {
        throw new LlmConnectionException("embeddingModelUnsupported",
                "Provider " + providerId() + " does not expose a Spring AI EmbeddingModel");
    }
}
