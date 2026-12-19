// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.service.LlmConnectionResolver;
import online.digitilius.llmconnection.service.LlmConnectionService;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import reactor.core.publisher.Flux;

/**
 * Spring AI {@link ChatModel} that resolves the default chat LLM connection on every call, so a change in the
 * connections screen takes effect without a restart. Supports both {@link #call(Prompt)} and
 * {@link #stream(Prompt)}.
 */
public class ResolvingChatModel implements ChatModel {

    private final LlmConnectionResolver resolver;
    private final LlmProviderRegistry providerRegistry;

    public ResolvingChatModel(LlmConnectionResolver resolver, LlmProviderRegistry providerRegistry) {
        this.resolver = resolver;
        this.providerRegistry = providerRegistry;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        return delegate().call(prompt);
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        return Flux.defer(() -> delegate().stream(prompt));
    }

    @Override
    public ChatOptions getOptions() {
        return ChatOptions.builder().build();
    }

    private ChatModel delegate() {
        LlmConnectionSnapshot snapshot = resolver.resolveDefault(LlmConnectionPurpose.CHAT);
        LlmConnectionService.requirePurpose(snapshot, LlmConnectionPurpose.CHAT);
        return providerRegistry.require(snapshot.provider()).chatModel(snapshot);
    }
}
