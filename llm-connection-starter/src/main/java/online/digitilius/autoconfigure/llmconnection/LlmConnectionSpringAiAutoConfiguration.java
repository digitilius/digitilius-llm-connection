// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.autoconfigure.llmconnection;

import online.digitilius.llmconnection.runtime.LlmProviderRegistry;
import online.digitilius.llmconnection.runtime.ResolvingChatModel;
import online.digitilius.llmconnection.runtime.ResolvingEmbeddingModel;
import online.digitilius.llmconnection.service.LlmConnectionResolver;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;

/**
 * Exposes the default LLM connection as Spring AI {@code ChatModel}, {@code EmbeddingModel} and
 * {@code ChatClient.Builder}, so Jmix AI Tools and plain Spring AI code use the connection from the database.
 * Every bean backs off when the host defines its own (for example via a Spring AI model starter).
 * Disable with {@code digitilius.llm.spring-ai.enabled=false}.
 */
@AutoConfiguration(
        after = LlmConnectionAutoConfiguration.class,
        afterName = {
                "org.springframework.ai.model.openai.autoconfigure.OpenAiChatAutoConfiguration",
                "org.springframework.ai.model.openai.autoconfigure.OpenAiEmbeddingAutoConfiguration"
        },
        beforeName = "org.springframework.ai.model.chat.client.autoconfigure.ChatClientAutoConfiguration")
@ConditionalOnClass(ChatModel.class)
@ConditionalOnProperty(prefix = "digitilius.llm.spring-ai", name = "enabled", havingValue = "true", matchIfMissing = true)
public class LlmConnectionSpringAiAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(ChatModel.class)
    public ResolvingChatModel llmConnectionChatModel(LlmConnectionResolver resolver,
                                                     LlmProviderRegistry providerRegistry) {
        return new ResolvingChatModel(resolver, providerRegistry);
    }

    @Bean
    @ConditionalOnMissingBean(EmbeddingModel.class)
    public ResolvingEmbeddingModel llmConnectionEmbeddingModel(LlmConnectionResolver resolver,
                                                               LlmProviderRegistry providerRegistry) {
        return new ResolvingEmbeddingModel(resolver, providerRegistry);
    }

    @Configuration(proxyBeanMethods = false)
    @ConditionalOnClass(ChatClient.class)
    static class ChatClientConfiguration {

        @Bean
        @Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)
        @ConditionalOnMissingBean(ChatClient.Builder.class)
        ChatClient.Builder llmConnectionChatClientBuilder(ChatModel chatModel) {
            return ChatClient.builder(chatModel);
        }
    }
}
