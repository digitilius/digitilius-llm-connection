// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import org.springframework.ai.chat.metadata.Usage;
import org.springframework.lang.Nullable;

/**
 * Token counts reported by an LLM provider for a single chat call.
 */
public record LlmUsage(
        @Nullable Integer promptTokens,
        @Nullable Integer completionTokens,
        @Nullable Integer totalTokens
) {

    public static final LlmUsage EMPTY = new LlmUsage(null, null, null);

    public static LlmUsage from(@Nullable Usage usage) {
        if (usage == null) {
            return EMPTY;
        }
        return new LlmUsage(
                usage.getPromptTokens(),
                usage.getCompletionTokens(),
                usage.getTotalTokens());
    }
}
