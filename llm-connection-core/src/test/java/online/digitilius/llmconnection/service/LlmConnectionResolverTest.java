// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.service;

import io.jmix.core.UnconstrainedDataManager;
import online.digitilius.llmconnection.AuthenticatedAsSystem;
import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.LlmConnectionTestSupport;
import online.digitilius.llmconnection.config.LlmConnectionProperties;
import online.digitilius.llmconnection.entity.LlmConnection;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.runtime.LlmConnectionSnapshot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ExtendWith(AuthenticatedAsSystem.class)
class LlmConnectionResolverTest {

    @Autowired
    UnconstrainedDataManager dataManager;

    @Autowired
    LlmConnectionResolver resolver;

    @Autowired
    LlmConnectionProperties properties;

    @Autowired
    JdbcTemplate jdbcTemplate;

    private LlmConnectionTestSupport support() {
        return new LlmConnectionTestSupport(dataManager, jdbcTemplate);
    }

    @AfterEach
    void tearDown() {
        jdbcTemplate.update("delete from LLM_MODEL_CONNECTION");
        properties.setApiKey("");
    }

    @Test
    void resolvesMarkedDefault() {
        LlmConnectionTestSupport support = support();
        support.save("other", true, false, "sk-other");
        LlmConnection def = support.save("primary", true, true, "sk-primary");

        LlmConnectionSnapshot snapshot = resolver.resolveDefault();

        assertThat(snapshot.code()).isEqualTo("primary");
        assertThat(snapshot.apiKey()).isEqualTo("sk-primary");
        assertThat(snapshot.id()).isEqualTo(def.getId());
    }

    @Test
    void resolvesSingleEnabledWhenNoDefault() {
        LlmConnectionTestSupport support = support();
        support.save("only", true, false, "sk-only");

        assertThat(resolver.resolveDefault().code()).isEqualTo("only");
    }

    @Test
    void requiresDefaultWhenSeveralEnabled() {
        LlmConnectionTestSupport support = support();
        support.save("one", true, false, "sk-one");
        support.save("two", true, false, "sk-two");

        assertThatThrownBy(() -> resolver.resolveDefault())
                .isInstanceOf(LlmConnectionException.class)
                .extracting(ex -> ((LlmConnectionException) ex).getCode())
                .isEqualTo("defaultRequired");
    }

    @Test
    void rejectsMultipleDefaults() {
        LlmConnectionTestSupport support = support();
        LlmConnection first = support.save("first", true, true, "sk-first");
        LlmConnection second = support.save("second", true, false, "sk-second");
        jdbcTemplate.update(
                "update LLM_MODEL_CONNECTION set DEFAULT_CONNECTION = true where ID = ?",
                second.getId());

        assertThatThrownBy(() -> resolver.resolveDefault())
                .isInstanceOf(LlmConnectionException.class)
                .extracting(ex -> ((LlmConnectionException) ex).getCode())
                .isEqualTo("multipleDefaults");

        jdbcTemplate.update(
                "update LLM_MODEL_CONNECTION set DEFAULT_CONNECTION = false where ID = ?",
                first.getId());
    }

    @Test
    void resolvesPurposeSpecificDefaultsSimultaneously() {
        LlmConnectionTestSupport support = support();
        support.save("chat-extra", true, false, LlmConnectionPurpose.CHAT, "sk-chat-extra");
        support.save("chat-primary", true, true, LlmConnectionPurpose.CHAT, "sk-chat");
        support.save("embed-extra", true, false, LlmConnectionPurpose.EMBEDDING, "sk-embed-extra");
        support.save("embed-primary", true, true, LlmConnectionPurpose.EMBEDDING, "sk-embed");

        LlmConnectionSnapshot chat = resolver.resolveDefault(LlmConnectionPurpose.CHAT);
        LlmConnectionSnapshot embed = resolver.resolveDefault(LlmConnectionPurpose.EMBEDDING);

        assertThat(chat.code()).isEqualTo("chat-primary");
        assertThat(chat.apiKey()).isEqualTo("sk-chat");
        assertThat(embed.code()).isEqualTo("embed-primary");
        assertThat(embed.apiKey()).isEqualTo("sk-embed");
    }

    @Test
    void resolveDefaultByPurposeMatchesBothAndSingleEligible() {
        LlmConnectionTestSupport support = support();
        support.save("chat-only", true, false, LlmConnectionPurpose.CHAT, "sk-chat");
        support.save("embed-only", true, false, LlmConnectionPurpose.EMBEDDING, "sk-embed");

        assertThat(resolver.resolveDefault(LlmConnectionPurpose.CHAT).code()).isEqualTo("chat-only");
        assertThat(resolver.resolveDefault(LlmConnectionPurpose.EMBEDDING).code()).isEqualTo("embed-only");

        support.save("all-in-one", true, true, LlmConnectionPurpose.BOTH, "sk-both");
        assertThat(resolver.resolveDefault(LlmConnectionPurpose.CHAT).code()).isEqualTo("all-in-one");
        assertThat(resolver.resolveDefault(LlmConnectionPurpose.EMBEDDING).code()).isEqualTo("all-in-one");
    }

    @Test
    void resolveDefaultByPurposeRequiresDefaultWhenMultipleEligible() {
        LlmConnectionTestSupport support = support();
        support.save("chat-1", true, false, LlmConnectionPurpose.CHAT, "sk-1");
        support.save("chat-2", true, false, LlmConnectionPurpose.CHAT, "sk-2");
        support.save("embed-only", true, false, LlmConnectionPurpose.EMBEDDING, "sk-3");

        assertThatThrownBy(() -> resolver.resolveDefault(LlmConnectionPurpose.CHAT))
                .isInstanceOf(LlmConnectionException.class)
                .extracting(ex -> ((LlmConnectionException) ex).getCode())
                .isEqualTo("defaultRequired");
        assertThat(resolver.resolveDefault(LlmConnectionPurpose.EMBEDDING).code()).isEqualTo("embed-only");
    }

    @Test
    void resolveDefaultByPurposeFallsBackToEnvironmentWhenNoEligibleConnection() {
        LlmConnectionTestSupport support = support();
        support.save("chat-only", true, true, LlmConnectionPurpose.CHAT, "sk-chat");
        properties.setApiKey("sk-env");

        assertThat(resolver.resolveDefault(LlmConnectionPurpose.CHAT).code()).isEqualTo("chat-only");
        LlmConnectionSnapshot embed = resolver.resolveDefault(LlmConnectionPurpose.EMBEDDING);
        assertThat(embed.fromEnvironment()).isTrue();
        assertThat(embed.code()).isEqualTo("env");
    }

    @Test
    void resolvesByCode() {
        LlmConnectionTestSupport support = support();
        support.save("named", true, true, "sk-named");

        assertThat(resolver.resolveByCode("named").apiKey()).isEqualTo("sk-named");
    }

    @Test
    void fallsBackToEnvironment() {
        properties.setApiKey("sk-env");

        LlmConnectionSnapshot snapshot = resolver.resolveDefault();

        assertThat(snapshot.fromEnvironment()).isTrue();
        assertThat(snapshot.apiKey()).isEqualTo("sk-env");
        assertThat(snapshot.code()).isEqualTo("env");
    }
}
