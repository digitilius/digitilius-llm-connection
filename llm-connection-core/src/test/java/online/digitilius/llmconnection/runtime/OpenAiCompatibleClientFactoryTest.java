// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.entity.LlmProviders;
import org.junit.jupiter.api.Test;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.OpenAiEmbeddingModel;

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
        LlmConnectionSnapshot noModel = new LlmConnectionSnapshot(null, "x", LlmProviders.OPENAI_COMPATIBLE,
                LlmConnectionPurpose.BOTH, null, "sk-x", "m", " ", null, null, null, false);
        assertThatThrownBy(() -> factory.embeddingModel(noModel))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("embeddingModelRequired");
    }

    @Test
    void normalizeBaseUrl() {
        assertThat(OpenAiCompatibleClientFactory.normalizeBaseUrl("https://api.openai.com/")).isEqualTo("https://api.openai.com");
        assertThat(OpenAiCompatibleClientFactory.normalizeBaseUrl("https://h.io//")).isEqualTo("https://h.io");
        assertThat(OpenAiCompatibleClientFactory.normalizeBaseUrl("https://h.io/v1/chat/completions")).isEqualTo("https://h.io");
        assertThat(OpenAiCompatibleClientFactory.normalizeBaseUrl("https://h.io/v1/chat/completions/")).isEqualTo("https://h.io");
        assertThat(OpenAiCompatibleClientFactory.normalizeBaseUrl("https://h.io/api/chat/completions")).isEqualTo("https://h.io/api");
        assertThat(OpenAiCompatibleClientFactory.normalizeBaseUrl(" https://h.io/v1 ")).isEqualTo("https://h.io/v1");
        assertThat(OpenAiCompatibleClientFactory.normalizeBaseUrl(null)).isEqualTo("https://api.openai.com");
        assertThat(OpenAiCompatibleClientFactory.normalizeBaseUrl("", "https://openrouter.ai/api/")).isEqualTo("https://openrouter.ai/api");
        assertThat(OpenAiCompatibleClientFactory.normalizeBaseUrl(" ", "")).isEqualTo("https://api.openai.com");
        assertThat(OpenAiCompatibleClientFactory.modelsUrl("https://h.io/v1/")).isEqualTo("https://h.io/v1/models");
    }
}
