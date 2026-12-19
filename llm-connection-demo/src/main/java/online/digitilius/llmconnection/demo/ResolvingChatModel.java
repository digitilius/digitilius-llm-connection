// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.demo;

import online.digitilius.llmconnection.runtime.OpenAiCompatibleClientFactory;
import online.digitilius.llmconnection.service.LlmConnectionResolver;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.openai.OpenAiChatModel;
import reactor.core.publisher.Flux;

class ResolvingChatModel implements ChatModel {

    private final LlmConnectionResolver resolver;
    private final OpenAiCompatibleClientFactory clientFactory;

    ResolvingChatModel(LlmConnectionResolver resolver, OpenAiCompatibleClientFactory clientFactory) {
        this.resolver = resolver;
        this.clientFactory = clientFactory;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        return delegate().call(prompt);
    }

    @Override
    public Flux<ChatResponse> stream(Prompt prompt) {
        return delegate().stream(prompt);
    }

    @Override
    public ChatOptions getOptions() {
        return ChatOptions.builder().build();
    }

    private OpenAiChatModel delegate() {
        return clientFactory.chatModel(resolver.resolveDefault());
    }
}
