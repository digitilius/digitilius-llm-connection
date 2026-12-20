// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.entity.LlmProviders;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

@Component
public class OpenAiCompatibleAdapter implements LlmClientAdapter {

    private final OpenAiCompatibleClientFactory clientFactory;
    private volatile Duration cachedPingTimeout;
    private volatile HttpClient cachedPingClient;

    public OpenAiCompatibleAdapter(OpenAiCompatibleClientFactory clientFactory) {
        this.clientFactory = clientFactory;
    }

    @Override
    public String providerId() {
        return LlmProviders.OPENAI_COMPATIBLE;
    }

    @Override
    public String defaultBaseUrl() {
        return OpenAiCompatibleClientFactory.OPENAI_BASE_URL;
    }

    @Override
    public String chat(LlmConnectionSnapshot snapshot, String userText) {
        return chatWithResult(snapshot, null, userText).content();
    }

    @Override
    public LlmChatResult chatWithResult(LlmConnectionSnapshot snapshot,
                                        @Nullable String systemPrompt,
                                        String userPrompt) {
        ChatResponse response = chatModel(snapshot).call(buildPrompt(systemPrompt, userPrompt));
        if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
            throw new LlmConnectionException("emptyResponse", "Model returned an empty chat response");
        }
        String content = response.getResult().getOutput().getText();
        ChatResponseMetadata metadata = response.getMetadata();
        LlmUsage usage = metadata == null ? LlmUsage.EMPTY : LlmUsage.from(metadata.getUsage());
        String model = (metadata != null && metadata.getModel() != null && !metadata.getModel().isBlank())
                ? metadata.getModel()
                : snapshot.chatModel();
        return new LlmChatResult(content == null ? "" : content, usage, model, snapshot.code());
    }

    @Override
    public Flux<String> stream(LlmConnectionSnapshot snapshot,
                               @Nullable String systemPrompt,
                               String userPrompt) {
        Prompt prompt = buildPrompt(systemPrompt, userPrompt);
        return Flux.defer(() -> chatModel(snapshot).stream(prompt))
                .mapNotNull(response -> {
                    if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
                        return null;
                    }
                    String text = response.getResult().getOutput().getText();
                    return (text == null || text.isEmpty()) ? null : text;
                });
    }

    @Override
    public Flux<LlmStreamChunk> streamWithUsage(LlmConnectionSnapshot snapshot,
                                                @Nullable String systemPrompt,
                                                String userPrompt) {
        Prompt prompt = promptWithStreamUsage(buildPrompt(systemPrompt, userPrompt));
        return Flux.defer(() -> chatModel(snapshot).stream(prompt))
                .map(response -> mapStreamResponse(response, snapshot))
                .filter(OpenAiCompatibleAdapter::shouldEmitStreamChunk);
    }

    @Override
    public float[] embed(LlmConnectionSnapshot snapshot, String text) {
        float[] vector = embeddingModel(snapshot).embed(text == null ? "" : text);
        return vector == null ? new float[0] : vector;
    }

    @Override
    public ChatModel chatModel(LlmConnectionSnapshot snapshot) {
        return clientFactory.chatModel(snapshot, defaultBaseUrl());
    }

    @Override
    public EmbeddingModel embeddingModel(LlmConnectionSnapshot snapshot) {
        return clientFactory.embeddingModel(snapshot, defaultBaseUrl());
    }

    @Override
    public boolean ping(LlmConnectionSnapshot snapshot) {
        if (snapshot.apiKey() == null || snapshot.apiKey().isBlank()) {
            return false;
        }
        Duration timeout = clientFactory.pingTimeout();
        try {
            HttpRequest request = HttpRequest.newBuilder(
                            URI.create(OpenAiCompatibleClientFactory.modelsUrl(snapshot.baseUrl(), defaultBaseUrl())))
                    .timeout(timeout)
                    .header("Authorization", "Bearer " + snapshot.apiKey())
                    .GET()
                    .build();
            HttpResponse<Void> response = pingHttpClient(timeout).send(request, HttpResponse.BodyHandlers.discarding());
            return response.statusCode() >= 200 && response.statusCode() < 300;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        } catch (IOException | RuntimeException exception) {
            return false;
        }
    }

    private HttpClient pingHttpClient(Duration timeout) {
        HttpClient client = cachedPingClient;
        if (client != null && timeout.equals(cachedPingTimeout)) {
            return client;
        }
        synchronized (this) {
            if (cachedPingClient == null || !timeout.equals(cachedPingTimeout)) {
                cachedPingClient = HttpClient.newBuilder()
                        .connectTimeout(timeout)
                        .build();
                cachedPingTimeout = timeout;
            }
            return cachedPingClient;
        }
    }

    static Prompt buildPrompt(@Nullable String systemPrompt, @Nullable String userPrompt) {
        List<Message> messages = new ArrayList<>(2);
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            messages.add(new SystemMessage(systemPrompt));
        }
        messages.add(new UserMessage(userPrompt == null ? "" : userPrompt));
        return new Prompt(messages);
    }

    static Prompt promptWithStreamUsage(Prompt base) {
        OpenAiChatOptions options = OpenAiChatOptions.builder()
                .streamOptions(OpenAiChatOptions.StreamOptions.builder()
                        .includeUsage(true)
                        .build())
                .build();
        return new Prompt(base.getInstructions(), options);
    }

    private static LlmStreamChunk mapStreamResponse(@Nullable ChatResponse response,
                                                    LlmConnectionSnapshot snapshot) {
        String text = "";
        if (response != null && response.getResult() != null && response.getResult().getOutput() != null) {
            String chunkText = response.getResult().getOutput().getText();
            text = chunkText == null ? "" : chunkText;
        }
        ChatResponseMetadata metadata = response == null ? null : response.getMetadata();
        LlmUsage usage = metadata == null ? LlmUsage.EMPTY : LlmUsage.from(metadata.getUsage());
        LlmUsage emittedUsage = hasUsage(usage) ? usage : null;
        String model = null;
        if (emittedUsage != null) {
            model = (metadata != null && metadata.getModel() != null && !metadata.getModel().isBlank())
                    ? metadata.getModel()
                    : snapshot.chatModel();
        }
        return new LlmStreamChunk(text, emittedUsage, model);
    }

    /** Spring AI reports an empty usage as zeros; treat null or all-zero counts as "no usage". */
    private static boolean hasUsage(LlmUsage usage) {
        return positive(usage.promptTokens()) || positive(usage.completionTokens()) || positive(usage.totalTokens());
    }

    private static boolean positive(@Nullable Integer value) {
        return value != null && value > 0;
    }

    private static boolean shouldEmitStreamChunk(LlmStreamChunk chunk) {
        boolean hasText = chunk.text() != null && !chunk.text().isEmpty();
        boolean hasUsage = chunk.usage() != null;
        return hasText || hasUsage;
    }
}
