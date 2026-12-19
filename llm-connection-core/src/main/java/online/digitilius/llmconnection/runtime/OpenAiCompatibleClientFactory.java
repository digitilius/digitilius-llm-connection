// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import com.openai.core.Timeout;
import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.config.LlmConnectionProperties;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.OpenAiEmbeddingModel;
import org.springframework.ai.openai.OpenAiEmbeddingOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Builds and caches Spring AI OpenAI clients from an {@link LlmConnectionSnapshot}.
 * Clients are cached in bounded LRU maps keyed by effective connection and timeout/retry settings
 * so repeated calls reuse the underlying OkHttp connection pools.
 */
@Component
public class OpenAiCompatibleClientFactory {

    public static final String OPENAI_BASE_URL = "https://api.openai.com";
    public static final int DEFAULT_MAX_CACHE_SIZE = 64;

    private final LlmConnectionProperties properties;
    private final Object chatCacheLock = new Object();
    private final Object embeddingCacheLock = new Object();
    private final Map<ChatCacheKey, OpenAiChatModel> chatModelCache;
    private final Map<EmbeddingCacheKey, OpenAiEmbeddingModel> embeddingModelCache;

    public OpenAiCompatibleClientFactory() {
        this(new LlmConnectionProperties(), DEFAULT_MAX_CACHE_SIZE);
    }

    @Autowired
    public OpenAiCompatibleClientFactory(LlmConnectionProperties properties) {
        this(properties, DEFAULT_MAX_CACHE_SIZE);
    }

    OpenAiCompatibleClientFactory(LlmConnectionProperties properties, int maxCacheSize) {
        this.properties = properties == null ? new LlmConnectionProperties() : properties;
        int limit = Math.max(1, maxCacheSize);
        this.chatModelCache = createLruMap(limit);
        this.embeddingModelCache = createLruMap(limit);
    }

    public OpenAiChatModel chatModel(LlmConnectionSnapshot snapshot) {
        return chatModel(snapshot, OPENAI_BASE_URL);
    }

    public OpenAiChatModel chatModel(LlmConnectionSnapshot snapshot, @Nullable String defaultBaseUrl) {
        requireKey(snapshot);
        if (snapshot.chatModel() == null || snapshot.chatModel().isBlank()) {
            throw new LlmConnectionException("chatModelRequired", "Chat model is required");
        }
        String model = snapshot.chatModel().trim();
        String baseUrl = normalizeBaseUrl(snapshot.baseUrl(), defaultBaseUrl);
        Double temperature = parseTemperature(snapshot.temperature());
        Integer maxTokens = (snapshot.maxTokens() != null && snapshot.maxTokens() > 0) ? snapshot.maxTokens() : null;
        Duration connectTimeout = properties.getTimeout().getConnect();
        Duration readTimeout = properties.getTimeout().getRead();
        int maxRetries = Math.max(0, properties.getRetry().getMaxAttempts() - 1);

        ChatCacheKey key = new ChatCacheKey(
                baseUrl,
                sha256Hex(snapshot.apiKey()),
                model,
                temperature,
                maxTokens,
                connectTimeout,
                readTimeout,
                maxRetries);

        synchronized (chatCacheLock) {
            OpenAiChatModel cached = chatModelCache.get(key);
            if (cached != null) {
                return cached;
            }
            OpenAiChatModel created = buildChatModel(
                    baseUrl, snapshot.apiKey(), model, temperature, maxTokens, connectTimeout, readTimeout, maxRetries);
            chatModelCache.put(key, created);
            return created;
        }
    }

    public OpenAiEmbeddingModel embeddingModel(LlmConnectionSnapshot snapshot) {
        return embeddingModel(snapshot, OPENAI_BASE_URL);
    }

    public OpenAiEmbeddingModel embeddingModel(LlmConnectionSnapshot snapshot, @Nullable String defaultBaseUrl) {
        requireKey(snapshot);
        if (snapshot.embeddingModel() == null || snapshot.embeddingModel().isBlank()) {
            throw new LlmConnectionException("embeddingModelRequired", "Embedding model is required");
        }
        String model = snapshot.embeddingModel().trim();
        String baseUrl = normalizeBaseUrl(snapshot.baseUrl(), defaultBaseUrl);
        Duration connectTimeout = properties.getTimeout().getConnect();
        Duration readTimeout = properties.getTimeout().getRead();
        int maxRetries = Math.max(0, properties.getRetry().getMaxAttempts() - 1);

        EmbeddingCacheKey key = new EmbeddingCacheKey(
                baseUrl,
                sha256Hex(snapshot.apiKey()),
                model,
                connectTimeout,
                readTimeout,
                maxRetries);

        synchronized (embeddingCacheLock) {
            OpenAiEmbeddingModel cached = embeddingModelCache.get(key);
            if (cached != null) {
                return cached;
            }
            OpenAiEmbeddingModel created = buildEmbeddingModel(
                    baseUrl, snapshot.apiKey(), model, connectTimeout, readTimeout, maxRetries);
            embeddingModelCache.put(key, created);
            return created;
        }
    }

    public Duration pingTimeout() {
        return properties.getTimeout().getPing();
    }

    public void clearCache() {
        synchronized (chatCacheLock) {
            chatModelCache.clear();
        }
        synchronized (embeddingCacheLock) {
            embeddingModelCache.clear();
        }
    }

    int chatModelCacheSize() {
        synchronized (chatCacheLock) {
            return chatModelCache.size();
        }
    }

    int embeddingModelCacheSize() {
        synchronized (embeddingCacheLock) {
            return embeddingModelCache.size();
        }
    }

    private static OpenAiChatModel buildChatModel(String baseUrl,
                                                  String apiKey,
                                                  String model,
                                                  @Nullable Double temperature,
                                                  @Nullable Integer maxTokens,
                                                  Duration connectTimeout,
                                                  Duration readTimeout,
                                                  int maxRetries) {
        OpenAiChatOptions.Builder options = OpenAiChatOptions.builder()
                .model(model)
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .timeout(readTimeout)
                .maxRetries(maxRetries);
        if (maxTokens != null) {
            options.maxTokens(maxTokens);
        }
        if (temperature != null) {
            options.temperature(temperature);
        }
        Timeout httpTimeout = Timeout.builder()
                .connect(connectTimeout)
                .read(readTimeout)
                .write(readTimeout)
                .request(readTimeout)
                .build();
        return OpenAiChatModel.builder()
                .options(options.build())
                .httpClientBuilderCustomizer(builder -> builder.timeout(httpTimeout))
                .build();
    }

    private static OpenAiEmbeddingModel buildEmbeddingModel(String baseUrl,
                                                            String apiKey,
                                                            String model,
                                                            Duration connectTimeout,
                                                            Duration readTimeout,
                                                            int maxRetries) {
        OpenAiEmbeddingOptions options = OpenAiEmbeddingOptions.builder()
                .model(model)
                .baseUrl(baseUrl)
                .apiKey(apiKey)
                .timeout(readTimeout)
                .maxRetries(maxRetries)
                .build();
        Timeout httpTimeout = Timeout.builder()
                .connect(connectTimeout)
                .read(readTimeout)
                .write(readTimeout)
                .request(readTimeout)
                .build();
        return OpenAiEmbeddingModel.builder()
                .options(options)
                .httpClientBuilderCustomizer(builder -> builder.timeout(httpTimeout))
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

    private static <K, V> Map<K, V> createLruMap(int maxSize) {
        return new LinkedHashMap<>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
                return size() > maxSize;
            }
        };
    }

    private static String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }

    private record ChatCacheKey(
            String baseUrl,
            String apiKeyHash,
            String model,
            @Nullable Double temperature,
            @Nullable Integer maxTokens,
            Duration connectTimeout,
            Duration readTimeout,
            int maxRetries
    ) {
    }

    private record EmbeddingCacheKey(
            String baseUrl,
            String apiKeyHash,
            String model,
            Duration connectTimeout,
            Duration readTimeout,
            int maxRetries
    ) {
    }
}
