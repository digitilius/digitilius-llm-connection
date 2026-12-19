// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.entity.LlmProviders;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Component
public class OpenAiCompatibleAdapter implements LlmClientAdapter {

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    private final OpenAiCompatibleClientFactory clientFactory;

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
        ChatResponse response = chatModel(snapshot)
                .call(new Prompt(new UserMessage(userText == null ? "" : userText)));
        if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
            throw new LlmConnectionException("emptyResponse", "Model returned an empty chat response");
        }
        return response.getResult().getOutput().getText();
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
        try {
            HttpRequest request = HttpRequest.newBuilder(
                            URI.create(OpenAiCompatibleClientFactory.modelsUrl(snapshot.baseUrl(), defaultBaseUrl())))
                    .timeout(Duration.ofSeconds(4))
                    .header("Authorization", "Bearer " + snapshot.apiKey())
                    .GET()
                    .build();
            HttpResponse<Void> response = HTTP.send(request, HttpResponse.BodyHandlers.discarding());
            return response.statusCode() >= 200 && response.statusCode() < 300;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        } catch (IOException | RuntimeException exception) {
            return false;
        }
    }
}
