// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.LlmConnectionException;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

@Component
public class LlmProviderRegistry {

    private final List<LlmClientAdapter> adapters;

    public LlmProviderRegistry(List<LlmClientAdapter> adapters) {
        this.adapters = adapters;
    }

    public List<String> providerIds() {
        return adapters.stream()
                .map(LlmClientAdapter::providerId)
                .distinct()
                .sorted()
                .toList();
    }

    public LlmClientAdapter require(String providerId) {
        if (providerId == null || providerId.isBlank()) {
            throw new LlmConnectionException("adapterMissing", "LLM provider is required");
        }
        return adapters.stream()
                .filter(adapter -> providerId.equals(adapter.providerId()))
                .findFirst()
                .orElseThrow(() -> new LlmConnectionException(
                        "adapterMissing",
                        "No LLM adapter for provider " + providerId));
    }

    public String defaultBaseUrl(String providerId) {
        return require(providerId).defaultBaseUrl();
    }

    public boolean isKnownDefaultBaseUrl(String url) {
        if (url == null || url.isBlank()) {
            return false;
        }
        String trimmed = url.trim();
        return adapters.stream().anyMatch(adapter -> trimmed.equals(adapter.defaultBaseUrl()));
    }

    public List<LlmClientAdapter> adapters() {
        return adapters.stream()
                .sorted(Comparator.comparing(LlmClientAdapter::providerId))
                .toList();
    }
}
