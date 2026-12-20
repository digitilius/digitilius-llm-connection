// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.service;

import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.runtime.LlmChatResult;
import online.digitilius.llmconnection.runtime.LlmClientAdapter;
import online.digitilius.llmconnection.runtime.LlmConnectionSnapshot;
import online.digitilius.llmconnection.runtime.LlmProviderRegistry;
import online.digitilius.llmconnection.runtime.LlmStreamChunk;
import online.digitilius.llmconnection.runtime.LlmUsage;
import online.digitilius.llmconnection.runtime.OpenAiCompatibleAdapter;
import online.digitilius.llmconnection.runtime.OpenAiCompatibleClientFactory;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.lang.Nullable;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LlmConnectionServiceTest {

    static class FakeAdapter implements LlmClientAdapter {
        RuntimeException failure;
        boolean up = true;
        String lastSystemPrompt;
        String lastUserPrompt;

        @Override
        public String providerId() {
            return "FAKE";
        }

        @Override
        public String chat(LlmConnectionSnapshot snapshot, String userText) {
            if (failure != null) {
                throw failure;
            }
            return "echo:" + userText;
        }

        @Override
        public LlmChatResult chatWithResult(LlmConnectionSnapshot snapshot,
                                            @Nullable String systemPrompt,
                                            String userPrompt) {
            this.lastSystemPrompt = systemPrompt;
            this.lastUserPrompt = userPrompt;
            if (failure != null) {
                throw failure;
            }
            return new LlmChatResult(
                    "echo:" + userPrompt,
                    new LlmUsage(12, 8, 20),
                    snapshot.chatModel(),
                    snapshot.code());
        }

        @Override
        public Flux<String> stream(LlmConnectionSnapshot snapshot,
                                   @Nullable String systemPrompt,
                                   String userPrompt) {
            this.lastSystemPrompt = systemPrompt;
            this.lastUserPrompt = userPrompt;
            if (failure != null) {
                return Flux.error(failure);
            }
            return Flux.just("Hel", "lo", "!");
        }

        @Override
        public Flux<LlmStreamChunk> streamWithUsage(LlmConnectionSnapshot snapshot,
                                                    @Nullable String systemPrompt,
                                                    String userPrompt) {
            this.lastSystemPrompt = systemPrompt;
            this.lastUserPrompt = userPrompt;
            if (failure != null) {
                return Flux.error(failure);
            }
            LlmUsage usage = new LlmUsage(12, 8, 20);
            return Flux.just(
                    new LlmStreamChunk("Hel", null, null),
                    new LlmStreamChunk("lo", null, null),
                    new LlmStreamChunk("", usage, snapshot.chatModel()));
        }

        @Override
        public float[] embed(LlmConnectionSnapshot snapshot, String text) {
            if (failure != null) {
                throw failure;
            }
            return new float[]{1f, 2f};
        }

        @Override
        public boolean ping(LlmConnectionSnapshot snapshot) {
            if (failure != null) {
                throw failure;
            }
            return up;
        }
    }

    private final FakeAdapter adapter = new FakeAdapter();
    private final LlmConnectionService service = new LlmConnectionService(new LlmProviderRegistry(List.of(adapter)));

    private static LlmConnectionSnapshot snapshot(String provider, LlmConnectionPurpose purpose) {
        return new LlmConnectionSnapshot(null, "c", provider, purpose, null, "sk-abcdef123456",
                "m", "e", null, null, null, false);
    }

    @Test
    void routesByPurpose() {
        assertThat(service.chat(snapshot("FAKE", LlmConnectionPurpose.CHAT), "hi")).isEqualTo("echo:hi");
        assertThat(service.testEmbed(snapshot("FAKE", LlmConnectionPurpose.BOTH))).hasSize(2);
        assertThatThrownBy(() -> service.chat(snapshot("FAKE", LlmConnectionPurpose.EMBEDDING), "hi"))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("purposeMismatch");
        assertThatThrownBy(() -> service.chatWithResult(snapshot("FAKE", LlmConnectionPurpose.EMBEDDING), null, "hi"))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("purposeMismatch");
        assertThatThrownBy(() -> service.stream(snapshot("FAKE", LlmConnectionPurpose.EMBEDDING), null, "hi"))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("purposeMismatch");
        assertThatThrownBy(() -> service.streamWithUsage(snapshot("FAKE", LlmConnectionPurpose.EMBEDDING), null, "hi"))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("purposeMismatch");
        assertThatThrownBy(() -> service.embed(snapshot("FAKE", LlmConnectionPurpose.CHAT), "x"))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("purposeMismatch");
    }

    @Test
    void chatWithResultReturnsUsageModelAndConnectionCode() {
        LlmChatResult result = service.chatWithResult(
                snapshot("FAKE", LlmConnectionPurpose.CHAT), "Be brief.", "Hello");

        assertThat(result.content()).isEqualTo("echo:Hello");
        assertThat(result.usage()).isEqualTo(new LlmUsage(12, 8, 20));
        assertThat(result.model()).isEqualTo("m");
        assertThat(result.connectionCode()).isEqualTo("c");
        assertThat(adapter.lastSystemPrompt).isEqualTo("Be brief.");
        assertThat(adapter.lastUserPrompt).isEqualTo("Hello");
    }

    @Test
    void streamEmitsChunksAndSanitizesErrors() {
        List<String> chunks = service.stream(
                snapshot("FAKE", LlmConnectionPurpose.CHAT), "Sys", "User").collectList().block();
        assertThat(chunks).containsExactly("Hel", "lo", "!");
        assertThat(adapter.lastSystemPrompt).isEqualTo("Sys");
        assertThat(adapter.lastUserPrompt).isEqualTo("User");

        adapter.failure = new RuntimeException("502 Bad Gateway with key sk-abcdef123456");
        assertThatThrownBy(() -> service.stream(
                snapshot("FAKE", LlmConnectionPurpose.CHAT), null, "User").collectList().block())
                .isInstanceOf(LlmConnectionException.class)
                .hasMessageStartingWith("Chat stream failed: 502 Bad Gateway")
                .hasMessageNotContaining("sk-abcdef123456")
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("chatFailed");
    }

    @Test
    void streamWithUsageEmitsChunksAndUsageAndSanitizesErrors() {
        List<LlmStreamChunk> chunks = service.streamWithUsage(
                snapshot("FAKE", LlmConnectionPurpose.CHAT), "Sys", "User").collectList().block();
        assertThat(chunks).hasSize(3);
        assertThat(chunks.get(0).text()).isEqualTo("Hel");
        assertThat(chunks.get(0).usage()).isNull();
        assertThat(chunks.get(2).text()).isEmpty();
        assertThat(chunks.get(2).usage()).isEqualTo(new LlmUsage(12, 8, 20));
        assertThat(chunks.get(2).model()).isEqualTo("m");
        assertThat(adapter.lastSystemPrompt).isEqualTo("Sys");
        assertThat(adapter.lastUserPrompt).isEqualTo("User");

        adapter.failure = new RuntimeException("502 Bad Gateway with key sk-abcdef123456");
        assertThatThrownBy(() -> service.streamWithUsage(
                snapshot("FAKE", LlmConnectionPurpose.CHAT), null, "User").collectList().block())
                .isInstanceOf(LlmConnectionException.class)
                .hasMessageStartingWith("Chat stream failed: 502 Bad Gateway")
                .hasMessageNotContaining("sk-abcdef123456")
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("chatFailed");
    }

    @Test
    void openAiAdapterExtractsUsageSystemPromptAndStreamChunks() {
        AtomicReference<Prompt> capturedPrompt = new AtomicReference<>();
        ChatModel stubChatModel = new ChatModel() {
            @Override
            public ChatResponse call(Prompt prompt) {
                capturedPrompt.set(prompt);
                ChatResponseMetadata metadata = ChatResponseMetadata.builder()
                        .model("gpt-4o-mini-2026")
                        .usage(new DefaultUsage(15, 25, 40))
                        .build();
                return new ChatResponse(List.of(new Generation(new AssistantMessage("Done."))), metadata);
            }

            @Override
            public Flux<ChatResponse> stream(Prompt prompt) {
                capturedPrompt.set(prompt);
                ChatResponseMetadata usageMetadata = ChatResponseMetadata.builder()
                        .model("gpt-4o-mini-stream")
                        .usage(new DefaultUsage(3, 7, 10))
                        .build();
                return Flux.just(
                        new ChatResponse(List.of(new Generation(new AssistantMessage("Part 1 ")))),
                        new ChatResponse(List.of(new Generation(new AssistantMessage("")))),
                        new ChatResponse(List.of(new Generation(new AssistantMessage("Part 2")))),
                        new ChatResponse(List.of(), usageMetadata)
                );
            }
        };

        OpenAiCompatibleAdapter openAiAdapter = new OpenAiCompatibleAdapter(new OpenAiCompatibleClientFactory()) {
            @Override
            public ChatModel chatModel(LlmConnectionSnapshot snapshot) {
                return stubChatModel;
            }
        };

        LlmConnectionSnapshot snap = snapshot("OPENAI_COMPATIBLE", LlmConnectionPurpose.CHAT);
        LlmChatResult result = openAiAdapter.chatWithResult(snap, "You are an editor.", "Check this.");
        assertThat(result.content()).isEqualTo("Done.");
        assertThat(result.usage()).isEqualTo(new LlmUsage(15, 25, 40));
        assertThat(result.model()).isEqualTo("gpt-4o-mini-2026");
        assertThat(result.connectionCode()).isEqualTo("c");

        List<Message> sentMessages = capturedPrompt.get().getInstructions();
        assertThat(sentMessages).hasSize(2);
        assertThat(sentMessages.get(0)).isInstanceOf(SystemMessage.class);
        assertThat(sentMessages.get(0).getText()).isEqualTo("You are an editor.");
        assertThat(sentMessages.get(1)).isInstanceOf(UserMessage.class);
        assertThat(sentMessages.get(1).getText()).isEqualTo("Check this.");

        List<String> streamed = openAiAdapter.stream(snap, null, "Stream me").collectList().block();
        assertThat(streamed).containsExactly("Part 1 ", "Part 2");
        assertThat(capturedPrompt.get().getInstructions()).hasSize(1);
        assertThat(streamUsageRequested(capturedPrompt.get())).isFalse();

        List<LlmStreamChunk> streamedWithUsage = openAiAdapter.streamWithUsage(snap, null, "Stream me")
                .collectList().block();
        assertThat(streamedWithUsage).hasSize(3);
        assertThat(streamedWithUsage.get(0).text()).isEqualTo("Part 1 ");
        assertThat(streamedWithUsage.get(1).text()).isEqualTo("Part 2");
        assertThat(streamedWithUsage.get(2).text()).isEmpty();
        assertThat(streamedWithUsage.get(2).usage()).isEqualTo(new LlmUsage(3, 7, 10));
        assertThat(streamedWithUsage.get(2).model()).isEqualTo("gpt-4o-mini-stream");
        assertThat(streamUsageRequested(capturedPrompt.get())).isTrue();
    }

    private static boolean streamUsageRequested(Prompt prompt) {
        ChatOptions options = prompt.getOptions();
        if (!(options instanceof OpenAiChatOptions openAiOptions)) {
            return false;
        }
        OpenAiChatOptions.StreamOptions streamOptions = openAiOptions.getStreamOptions();
        return streamOptions != null && Boolean.TRUE.equals(streamOptions.includeUsage());
    }

    @Test
    void unknownProviderIsReported() {
        assertThatThrownBy(() -> service.chat(snapshot("GONE", LlmConnectionPurpose.BOTH), "hi"))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("adapterMissing");
        assertThat(service.ping(snapshot("GONE", LlmConnectionPurpose.BOTH))).isFalse();
    }

    @Test
    void failureShowsRootCauseWithoutKey() {
        adapter.failure = new IllegalStateException("wrapper",
                new RuntimeException("401 Unauthorized: invalid key sk-abcdef123456 (Bearer sk-abcdef123456)"));
        assertThatThrownBy(() -> service.chat(snapshot("FAKE", LlmConnectionPurpose.BOTH), "hi"))
                .isInstanceOf(LlmConnectionException.class)
                .hasMessageStartingWith("Chat call failed: 401 Unauthorized")
                .hasMessageNotContaining("sk-abcdef123456")
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("chatFailed");
        assertThatThrownBy(() -> service.embed(snapshot("FAKE", LlmConnectionPurpose.BOTH), "x"))
                .hasMessageStartingWith("Embedding call failed: 401")
                .hasMessageNotContaining("sk-abcdef123456");
        assertThat(service.ping(snapshot("FAKE", LlmConnectionPurpose.BOTH))).isFalse();
    }

    @Test
    void describeFailureUsesClassNameWhenNoMessage() {
        assertThat(LlmConnectionService.describeFailure(new RuntimeException(new java.net.SocketTimeoutException()), null))
                .contains("SocketTimeoutException");
        assertThat(LlmConnectionService.sanitize("token xai-ABCDEFGH12 here", null)).isEqualTo("token *** here");
    }
}
