// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import org.springframework.lang.Nullable;

import java.math.BigDecimal;
import java.util.UUID;

public record LlmConnectionSnapshot(
        @Nullable UUID id,
        @Nullable String code,
        String provider,
        LlmConnectionPurpose purpose,
        String baseUrl,
        String apiKey,
        @Nullable String chatModel,
        @Nullable String embeddingModel,
        @Nullable String temperature,
        @Nullable Integer maxTokens,
        @Nullable BigDecimal pricePer1k,
        boolean fromEnvironment
) {
}
