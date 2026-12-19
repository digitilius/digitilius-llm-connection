// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.config.LlmConnectionProperties;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.entity.LlmProviders;
import org.junit.jupiter.api.Test;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.OpenAiEmbeddingModel;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OpenAiCompatibleClientFactoryTest {

    private final OpenAiCompatibleClientFactory factory = new OpenAiCompatibleClientFactory();

    static LlmConnectionSnapshot snapshot(String provider, String baseUrl, String temperature) {
        return new LlmConnectionSnapshot(null, "test", provider, LlmConnectionPurpose.BOTH, baseUrl,
                "sk-test-key", "gpt-4o-mini", "text-embedding-3-small", temperature, 256, null, false);
    }

    @Test
    void chatModelPassesBaseUrlKeyModelAndTemperature() {
        OpenAiChatModel model = factory.chatModel(
                snapshot(LlmProviders.OPENAI_COMPATIBLE, "https://gw.example.com/v1/chat/completions/", " 0,7 "));
        OpenAiChatOptions options = model.getOptions();
        assertThat(options.getBaseUrl()).isEqualTo("https://gw.example.com");
        assertThat(options.getApiKey()).isEqualTo("sk-test-key");
        assertThat(options.getModel()).isEqualTo("gpt-4o-mini");
        assertThat(options.getTemperature()).isEqualTo(0.7);
    }

    @Test
    void embeddingModelPassesBaseUrlKeyAndModel() {
        OpenAiEmbeddingModel model = factory.embeddingModel(
                snapshot(LlmProviders.OPENAI_COMPATIBLE, "https://gw.example.com/", null));
        assertThat(model.getOptions().getBaseUrl()).isEqualTo("https://gw.example.com");
        assertThat(model.getOptions().getApiKey()).isEqualTo("sk-test-key");
        assertThat(model.getOptions().getModel()).isEqualTo("text-embedding-3-small");
    }

    @Test
    void blankBaseUrlUsesAdapterDefault() {
        OpenRouterAdapter adapter = new OpenRouterAdapter(factory);
        LlmConnectionSnapshot blank = snapshot(LlmProviders.OPENROUTER, "  ", null);
        assertThat(((OpenAiChatModel) adapter.chatModel(blank)).getOptions().getBaseUrl())
                .isEqualTo("https://openrouter.ai/api");
        assertThat(((OpenAiEmbeddingModel) adapter.embeddingModel(blank)).getOptions().getBaseUrl())
                .isEqualTo("https://openrouter.ai/api");
        assertThat(OpenAiCompatibleClientFactory.modelsUrl(null, adapter.defaultBaseUrl()))
                .isEqualTo("https://openrouter.ai/api/v1/models");
    }

    @Test
    void xaiAdapterUsesXaiDefaults() {
        XaiAdapter adapter = new XaiAdapter(factory);
        assertThat(adapter.providerId()).isEqualTo(LlmProviders.XAI);
        assertThat(adapter.defaultBaseUrl()).isEqualTo("https://api.x.ai");
        assertThat(adapter.captionKey()).isEqualTo("online.digitilius.llmconnection.entity/LlmProvider.XAI");

        LlmConnectionSnapshot blank = snapshot(LlmProviders.XAI, "", null);
        assertThat(((OpenAiChatModel) adapter.chatModel(blank)).getOptions().getBaseUrl())
                .isEqualTo("https://api.x.ai");
        assertThat(((OpenAiEmbeddingModel) adapter.embeddingModel(blank)).getOptions().getBaseUrl())
                .isEqualTo("https://api.x.ai");
        assertThat(OpenAiCompatibleClientFactory.modelsUrl(null, adapter.defaultBaseUrl()))
                .isEqualTo("https://api.x.ai/v1/models");
    }

    @Test
    void appliesTimeoutAndRetryProperties() {
        LlmConnectionProperties properties = new LlmConnectionProperties();
        properties.getTimeout().setConnect(Duration.ofSeconds(5));
        properties.getTimeout().setRead(Duration.ofSeconds(45));
        properties.getTimeout().setPing(Duration.ofSeconds(3));
        properties.getRetry().setMaxAttempts(3);

        OpenAiCompatibleClientFactory customFactory = new OpenAiCompatibleClientFactory(properties);
        OpenAiChatModel chat = customFactory.chatModel(snapshot(LlmProviders.OPENAI_COMPATIBLE, null, null));
        OpenAiEmbeddingModel embed = customFactory.embeddingModel(snapshot(LlmProviders.OPENAI_COMPATIBLE, null, null));

        assertThat(chat.getOptions().getTimeout()).isEqualTo(Duration.ofSeconds(45));
        assertThat(chat.getOptions().getMaxRetries()).isEqualTo(2);
        assertThat(embed.getOptions().getTimeout()).isEqualTo(Duration.ofSeconds(45));
        assertThat(embed.getOptions().getMaxRetries()).isEqualTo(2);
        assertThat(customFactory.pingTimeout()).isEqualTo(Duration.ofSeconds(3));

        properties.getRetry().setMaxAttempts(1);
        OpenAiChatModel noRetryChat = customFactory.chatModel(snapshot(LlmProviders.OPENAI_COMPATIBLE, null, null));
        assertThat(noRetryChat).isNotSameAs(chat);
        assertThat(noRetryChat.getOptions().getMaxRetries()).isEqualTo(0);
    }

    @Test
    void cachesClientsAndInvalidatesOnConfigChangeOrEviction() {
        OpenAiCompatibleClientFactory boundedFactory =
                new OpenAiCompatibleClientFactory(new LlmConnectionProperties(), 2);

        LlmConnectionSnapshot first = snapshot(LlmProviders.OPENAI_COMPATIBLE, "https://api.openai.com", "0.5");
        OpenAiChatModel chat1 = boundedFactory.chatModel(first);
        OpenAiChatModel chat2 = boundedFactory.chatModel(first);
        assertThat(chat1).isSameAs(chat2);

        OpenAiEmbeddingModel embed1 = boundedFactory.embeddingModel(first);
        OpenAiEmbeddingModel embed2 = boundedFactory.embeddingModel(first);
        assertThat(embed1).isSameAs(embed2);

        LlmConnectionSnapshot changedTemp = snapshot(LlmProviders.OPENAI_COMPATIBLE, "https://api.openai.com", "0.9");
        OpenAiChatModel chatChanged = boundedFactory.chatModel(changedTemp);
        assertThat(chatChanged).isNotSameAs(chat1);
        assertThat(boundedFactory.chatModelCacheSize()).isEqualTo(2);

        // Adding a 3rd entry evicts the least recently used entry (first)
        LlmConnectionSnapshot third = snapshot(LlmProviders.OPENAI_COMPATIBLE, "https://other.example.com", "0.5");
        boundedFactory.chatModel(third);
        assertThat(boundedFactory.chatModelCacheSize()).isEqualTo(2);
        assertThat(boundedFactory.chatModel(first)).isNotSameAs(chat1);

        boundedFactory.clearCache();
        assertThat(boundedFactory.chatModelCacheSize()).isZero();
        assertThat(boundedFactory.embeddingModelCacheSize()).isZero();
    }

    @Test
    void invalidTemperatureFailsWithClearError() {
        assertThatThrownBy(() -> factory.chatModel(snapshot(LlmProviders.OPENAI_COMPATIBLE, null, "warm")))
                .isInstanceOf(LlmConnectionException.class)
                .hasMessageContaining("Temperature")
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("invalidTemperature");
        assertThatThrownBy(() -> OpenAiCompatibleClientFactory.parseTemperature("3"))
                .isInstanceOf(LlmConnectionException.class);
        assertThat(OpenAiCompatibleClientFactory.parseTemperature("  ")).isNull();
        assertThat(OpenAiCompatibleClientFactory.parseTemperature(" 1.5 ")).isEqualTo(1.5);
    }

    @Test
    void missingKeyOrModelIsReported() {
        LlmConnectionSnapshot noKey = new LlmConnectionSnapshot(null, "x", LlmProviders.OPENAI_COMPATIBLE,
                LlmConnectionPurpose.BOTH, null, " ", "m", "e", null, null, null, false);
        assertThatThrownBy(() -> factory.embeddingModel(noKey))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("apiKeyRequired");

        LlmConnectionSnapshot noChatModel = new LlmConnectionSnapshot(null, "x", LlmProviders.OPENAI_COMPATIBLE,
                LlmConnectionPurpose.BOTH, null, "sk-1", " ", "e", null, null, null, false);
        assertThatThrownBy(() -> factory.chatModel(noChatModel))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("chatModelRequired");

        LlmConnectionSnapshot noEmbedModel = new LlmConnectionSnapshot(null, "x", LlmProviders.OPENAI_COMPATIBLE,
                LlmConnectionPurpose.BOTH, null, "sk-1", "m", " ", null, null, null, false);
        assertThatThrownBy(() -> factory.embeddingModel(noEmbedModel))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("embeddingModelRequired");
    }
}
