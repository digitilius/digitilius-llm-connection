// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class LlmConnectionSnapshotTest {

    private static LlmConnectionSnapshot withKey(String key) {
        return new LlmConnectionSnapshot(null, "c", "OPENAI_COMPATIBLE", LlmConnectionPurpose.CHAT,
                "https://api.openai.com", key, "gpt", null, null, null, null, false);
    }

    @Test
    void toStringRedactsKey() {
        String text = withKey("sk-very-secret").toString();
        assertThat(text).doesNotContain("sk-very-secret").contains("apiKey=***").contains("code=c");
    }

    @Test
    void toStringShowsMissingKey() {
        assertThat(withKey(null).toString()).contains("apiKey=null");
        assertThat(withKey(" ").toString()).contains("apiKey=,");
    }

    @Test
    void accessorStillReturnsKey() {
        assertThat(withKey("sk-1").apiKey()).isEqualTo("sk-1");
    }
}
