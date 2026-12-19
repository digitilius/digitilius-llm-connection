// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.service;

import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.runtime.LlmClientAdapter;
import online.digitilius.llmconnection.runtime.LlmConnectionSnapshot;
import online.digitilius.llmconnection.runtime.LlmProviderRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LlmConnectionServiceTest {

    static class FakeAdapter implements LlmClientAdapter {
        RuntimeException failure;
        boolean up = true;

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
        assertThatThrownBy(() -> service.embed(snapshot("FAKE", LlmConnectionPurpose.CHAT), "x"))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("purposeMismatch");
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
