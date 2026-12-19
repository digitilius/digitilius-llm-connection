// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.LlmConnectionException;
import org.springframework.lang.Nullable;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingOptions;
import org.springframework.stereotype.Component;

/**
 * Builds Spring AI OpenAI clients from an {@link LlmConnectionSnapshot}.
 */
@Component
public class OpenAiCompatibleClientFactory {

    public static final String OPENAI_BASE_URL = "https://api.openai.com";

    public OpenAiChatModel chatModel(LlmConnectionSnapshot snapshot) {
        return chatModel(snapshot, OPENAI_BASE_URL);
    }

    public OpenAiChatModel chatModel(LlmConnectionSnapshot snapshot, @Nullable String defaultBaseUrl) {
        requireKey(snapshot);
        if (snapshot.chatModel() == null || snapshot.chatModel().isBlank()) {
            throw new LlmConnectionException("chatModelRequired", "Chat model is required");
        }
        OpenAiChatOptions.Builder options = OpenAiChatOptions.builder()
                .model(snapshot.chatModel().trim())
                .baseUrl(normalizeBaseUrl(snapshot.baseUrl(), defaultBaseUrl))
                .apiKey(snapshot.apiKey());
        if (snapshot.maxTokens() != null && snapshot.maxTokens() > 0) {
            options.maxTokens(snapshot.maxTokens());
        }
        Double temperature = parseTemperature(snapshot.temperature());
        if (temperature != null) {
            options.temperature(temperature);
        }
        return OpenAiChatModel.builder()
                .options(options.build())
                .build();
    }

    public OpenAiEmbeddingModel embeddingModel(LlmConnectionSnapshot snapshot) {
        return embeddingModel(snapshot, OPENAI_BASE_URL);
    }

    public OpenAiEmbeddingModel embeddingModel(LlmConnectionSnapshot snapshot, @Nullable String defaultBaseUrl) {
        requireKey(snapshot);
        if (snapshot.embeddingModel() == null || snapshot.embeddingModel().isBlank()) {
            throw new LlmConnectionException("embeddingModelRequired", "Embedding model is required");
        }
        OpenAiEmbeddingOptions options = OpenAiEmbeddingOptions.builder()
                .model(snapshot.embeddingModel().trim())
                .baseUrl(normalizeBaseUrl(snapshot.baseUrl(), defaultBaseUrl))
                .apiKey(snapshot.apiKey())
                .build();
        return OpenAiEmbeddingModel.builder()
                .options(options)
                .build();
    }

    /**
     * Parses a temperature value. Accepts surrounding whitespace and a decimal comma.
     *
     * @return the parsed value, or {@code null} when the value is blank
     * @throws LlmConnectionException with code {@code invalidTemperature} for malformed or out-of-range values
     */
    @Nullable
    public static Double parseTemperature(@Nullable String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String normalized = value.trim().replace(',', '.');
        double parsed;
        try {
            parsed = Double.parseDouble(normalized);
        } catch (NumberFormatException exception) {
            throw new LlmConnectionException("invalidTemperature",
                    "Temperature must be a number between 0 and 2, got '" + value.trim() + "'");
        }
        if (Double.isNaN(parsed) || parsed < 0 || parsed > 2) {
            throw new LlmConnectionException("invalidTemperature",
                    "Temperature must be a number between 0 and 2, got '" + value.trim() + "'");
        }
        return parsed;
    }

    public static String modelsUrl(@Nullable String baseUrl) {
        return modelsUrl(baseUrl, OPENAI_BASE_URL);
    }

    public static String modelsUrl(@Nullable String baseUrl, @Nullable String defaultBaseUrl) {
        String root = normalizeBaseUrl(baseUrl, defaultBaseUrl);
        if (root.endsWith("/v1")) {
            root = root.substring(0, root.length() - 3);
        }
        return root + "/v1/models";
    }

    public static String normalizeBaseUrl(@Nullable String baseUrl) {
        return normalizeBaseUrl(baseUrl, OPENAI_BASE_URL);
    }

    /**
     * Returns the API root for Spring AI: trims, strips trailing slashes and a trailing
     * {@code /v1/chat/completions} or {@code /chat/completions}. A blank value falls back to
     * {@code defaultBaseUrl}, and a blank default falls back to {@link #OPENAI_BASE_URL}.
     */
    public static String normalizeBaseUrl(@Nullable String baseUrl, @Nullable String defaultBaseUrl) {
        String url = baseUrl == null || baseUrl.isBlank() ? defaultBaseUrl : baseUrl;
        if (url == null || url.isBlank()) {
            url = OPENAI_BASE_URL;
        }
        url = stripTrailingSlashes(url.trim());
        if (url.endsWith("/v1/chat/completions")) {
            url = url.substring(0, url.length() - "/v1/chat/completions".length());
        } else if (url.endsWith("/chat/completions")) {
            url = url.substring(0, url.length() - "/chat/completions".length());
        }
        return stripTrailingSlashes(url);
    }

    private static String stripTrailingSlashes(String url) {
        String result = url;
        while (result.endsWith("/")) {
            result = result.substring(0, result.length() - 1);
        }
        return result;
    }

    private static void requireKey(LlmConnectionSnapshot snapshot) {
        if (snapshot.apiKey() == null || snapshot.apiKey().isBlank()) {
            throw new LlmConnectionException("apiKeyRequired", "API key is required");
        }
    }
}
