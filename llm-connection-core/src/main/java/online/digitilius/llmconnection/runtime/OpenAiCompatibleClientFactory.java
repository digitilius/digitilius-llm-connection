// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.LlmConnectionException;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingOptions;
import org.springframework.stereotype.Component;

@Component
public class OpenAiCompatibleClientFactory {

    public OpenAiChatModel chatModel(LlmConnectionSnapshot snapshot) {
        requireKey(snapshot);
        if (snapshot.chatModel() == null || snapshot.chatModel().isBlank()) {
            throw new LlmConnectionException("chatModelRequired", "Chat model is required");
        }
        OpenAiChatOptions.Builder options = OpenAiChatOptions.builder()
                .model(snapshot.chatModel())
                .baseUrl(normalizeBaseUrl(snapshot.baseUrl()))
                .apiKey(snapshot.apiKey());
        if (snapshot.maxTokens() != null && snapshot.maxTokens() > 0) {
            options.maxTokens(snapshot.maxTokens());
        }
        if (snapshot.temperature() != null && !snapshot.temperature().isBlank()) {
            options.temperature(Double.parseDouble(snapshot.temperature().trim()));
        }
        return OpenAiChatModel.builder()
                .options(options.build())
                .build();
    }

    public OpenAiEmbeddingModel embeddingModel(LlmConnectionSnapshot snapshot) {
        requireKey(snapshot);
        if (snapshot.embeddingModel() == null || snapshot.embeddingModel().isBlank()) {
            throw new LlmConnectionException("embeddingModelRequired", "Embedding model is required");
        }
        OpenAiEmbeddingOptions options = OpenAiEmbeddingOptions.builder()
                .model(snapshot.embeddingModel())
                .build();
        return OpenAiEmbeddingModel.builder()
                .options(options)
                .build();
    }

    public static String modelsUrl(String baseUrl) {
        String root = normalizeBaseUrl(baseUrl);
        while (root.endsWith("/")) {
            root = root.substring(0, root.length() - 1);
        }
        if (root.endsWith("/v1")) {
            root = root.substring(0, root.length() - 3);
        }
        return root + "/v1/models";
    }

    public static String normalizeBaseUrl(String baseUrl) {
        if (baseUrl == null || baseUrl.isBlank()) {
            return "https://api.openai.com";
        }
        String url = baseUrl.trim();
        if (url.endsWith("/v1/chat/completions")) {
            return url.substring(0, url.length() - "/v1/chat/completions".length());
        }
        if (url.endsWith("/chat/completions")) {
            return url.substring(0, url.length() - "/chat/completions".length());
        }
        return url;
    }

    private static void requireKey(LlmConnectionSnapshot snapshot) {
        if (snapshot.apiKey() == null || snapshot.apiKey().isBlank()) {
            throw new LlmConnectionException("apiKeyRequired", "API key is required");
        }
    }
}
