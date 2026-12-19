// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.service.LlmConnectionResolver;
import online.digitilius.llmconnection.service.LlmConnectionService;
import org.springframework.ai.document.Document;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.ai.embedding.EmbeddingRequest;
import org.springframework.ai.embedding.EmbeddingResponse;

/**
 * Spring AI {@link EmbeddingModel} that resolves the default embedding LLM connection on every call.
 */
public class ResolvingEmbeddingModel implements EmbeddingModel {

    private final LlmConnectionResolver resolver;
    private final LlmProviderRegistry providerRegistry;

    public ResolvingEmbeddingModel(LlmConnectionResolver resolver, LlmProviderRegistry providerRegistry) {
        this.resolver = resolver;
        this.providerRegistry = providerRegistry;
    }

    @Override
    public EmbeddingResponse call(EmbeddingRequest request) {
        return delegate().call(request);
    }

    @Override
    public float[] embed(Document document) {
        return delegate().embed(document);
    }

    private EmbeddingModel delegate() {
        LlmConnectionSnapshot snapshot = resolver.resolveDefault(LlmConnectionPurpose.EMBEDDING);
        LlmConnectionService.requirePurpose(snapshot, LlmConnectionPurpose.EMBEDDING);
        return providerRegistry.require(snapshot.provider()).embeddingModel(snapshot);
    }
}
