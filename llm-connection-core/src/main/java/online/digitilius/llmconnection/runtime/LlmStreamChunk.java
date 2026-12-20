// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import org.springframework.lang.Nullable;

/**
 * One element of a streaming chat response.
 * <p>
 * Emission contract (see also {@link LlmClientAdapter#streamWithUsage}):
 * <ol>
 *   <li>Text deltas arrive in order, same as {@link LlmClientAdapter#stream}.</li>
 *   <li>{@code usage} and {@code model} may appear on a chunk whose {@code text} is empty (typically the last chunk).</li>
 *   <li>Chunks with both empty {@code text} and no usage ({@link LlmUsage#EMPTY} counts as no usage) are not emitted.</li>
 *   <li>Errors are reported as {@link online.digitilius.llmconnection.LlmConnectionException} with code {@code chatFailed}.</li>
 *   <li>For token accounting, prefer the last emitted chunk with non-null usage (some providers may send usage more than once).</li>
 * </ol>
 */
public record LlmStreamChunk(
        String text,
        @Nullable LlmUsage usage,
        @Nullable String model
) {
}