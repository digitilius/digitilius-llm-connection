// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.autoconfigure.llmconnection;

import online.digitilius.llmconnection.LlmConnectionConfiguration;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Import;

@AutoConfiguration
@Import(LlmConnectionConfiguration.class)
public class LlmConnectionAutoConfiguration {
}
