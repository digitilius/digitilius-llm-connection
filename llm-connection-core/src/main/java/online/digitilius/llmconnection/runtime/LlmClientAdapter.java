// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.LlmConnectionException;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;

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
