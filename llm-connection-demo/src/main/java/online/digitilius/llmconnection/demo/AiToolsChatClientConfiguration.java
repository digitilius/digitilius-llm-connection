// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.demo;

import online.digitilius.llmconnection.runtime.OpenAiCompatibleClientFactory;
import online.digitilius.llmconnection.service.LlmConnectionResolver;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class AiToolsChatClientConfiguration {

    @Bean
    @ConditionalOnMissingBean(ChatClient.Builder.class)
    ChatClient.Builder chatClientBuilder(LlmConnectionResolver resolver,
                                         OpenAiCompatibleClientFactory clientFactory) {
        return ChatClient.builder(new ResolvingChatModel(resolver, clientFactory));
    }
}
