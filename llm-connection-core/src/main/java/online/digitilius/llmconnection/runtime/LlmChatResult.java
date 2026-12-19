// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import org.springframework.lang.Nullable;

/**
 * Result of a chat completion call including token usage and connection metadata.
 */
public record LlmChatResult(
        String content,
        LlmUsage usage,
        @Nullable String model,
        @Nullable String connectionCode
) {
}
