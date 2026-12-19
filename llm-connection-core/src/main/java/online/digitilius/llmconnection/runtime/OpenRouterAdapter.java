// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.entity.LlmProviders;
import org.springframework.stereotype.Component;

@Component
public class OpenRouterAdapter extends OpenAiCompatibleAdapter {

    public OpenRouterAdapter(OpenAiCompatibleClientFactory clientFactory) {
        super(clientFactory);
    }

    @Override
    public String providerId() {
        return LlmProviders.OPENROUTER;
    }

    @Override
    public String defaultBaseUrl() {
        return "https://openrouter.ai/api";
    }
}
