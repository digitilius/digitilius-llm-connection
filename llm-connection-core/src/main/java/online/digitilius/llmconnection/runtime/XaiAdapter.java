// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.entity.LlmProviders;
import org.springframework.stereotype.Component;

@Component
public class XaiAdapter extends OpenAiCompatibleAdapter {

    public static final String XAI_BASE_URL = "https://api.x.ai";

    public XaiAdapter(OpenAiCompatibleClientFactory clientFactory) {
        super(clientFactory);
    }

    @Override
    public String providerId() {
        return LlmProviders.XAI;
    }

    @Override
    public String defaultBaseUrl() {
        return XAI_BASE_URL;
    }
}
