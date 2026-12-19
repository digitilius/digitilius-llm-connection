// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.listener;

import io.jmix.core.UnconstrainedDataManager;
import online.digitilius.llmconnection.AuthenticatedAsSystem;
import online.digitilius.llmconnection.LlmConnectionTestSupport;
import online.digitilius.llmconnection.entity.LlmConnection;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ExtendWith(AuthenticatedAsSystem.class)
class LlmConnectionDefaultListenerTest {

    @Autowired
    UnconstrainedDataManager dataManager;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @AfterEach
    void tearDown() {
        jdbcTemplate.update("delete from LLM_MODEL_CONNECTION");
    }

    @Test
    void clearsPreviousDefault() {
        LlmConnectionTestSupport support = new LlmConnectionTestSupport(dataManager, jdbcTemplate);
        LlmConnection first = support.save("first", true, true, "sk-first");
        support.save("second", true, true, "sk-second");

        LlmConnection reloadedFirst = reload(first);
        LlmConnection reloadedSecond = loadByCode("second");

        assertThat(reloadedFirst.getDefaultConnection()).isFalse();
        assertThat(reloadedSecond.getDefaultConnection()).isTrue();
    }

    @Test
    void preservesNonOverlappingChatAndEmbeddingDefaults() {
        LlmConnectionTestSupport support = new LlmConnectionTestSupport(dataManager, jdbcTemplate);
        LlmConnection chat = support.save("chat-def", true, true, LlmConnectionPurpose.CHAT, "sk-chat");
        LlmConnection embed = support.save("embed-def", true, true, LlmConnectionPurpose.EMBEDDING, "sk-embed");

        assertThat(reload(chat).getDefaultConnection()).isTrue();
        assertThat(reload(embed).getDefaultConnection()).isTrue();
    }

    @Test
    void savingChatDefaultClearsOtherChatAndBothButKeepsEmbedding() {
        LlmConnectionTestSupport support = new LlmConnectionTestSupport(dataManager, jdbcTemplate);
        LlmConnection oldChat = support.save("chat-1", true, true, LlmConnectionPurpose.CHAT, "sk-1");
        LlmConnection embed = support.save("embed-1", true, true, LlmConnectionPurpose.EMBEDDING, "sk-2");
        LlmConnection newChat = support.save("chat-2", true, true, LlmConnectionPurpose.CHAT, "sk-3");

        assertThat(reload(oldChat).getDefaultConnection()).isFalse();
        assertThat(reload(embed).getDefaultConnection()).isTrue();
        assertThat(reload(newChat).getDefaultConnection()).isTrue();

        LlmConnection both = support.save("both-1", true, true, LlmConnectionPurpose.BOTH, "sk-4");
        assertThat(reload(newChat).getDefaultConnection()).isFalse();
        assertThat(reload(embed).getDefaultConnection()).isFalse();
        assertThat(reload(both).getDefaultConnection()).isTrue();

        LlmConnection chatAgain = support.save("chat-3", true, true, LlmConnectionPurpose.CHAT, "sk-5");
        assertThat(reload(both).getDefaultConnection()).isFalse();
        assertThat(reload(chatAgain).getDefaultConnection()).isTrue();
    }

    @Test
    void savingEmbeddingDefaultClearsBothButKeepsChat() {
        LlmConnectionTestSupport support = new LlmConnectionTestSupport(dataManager, jdbcTemplate);
        LlmConnection chat = support.save("chat-1", true, true, LlmConnectionPurpose.CHAT, "sk-1");
        LlmConnection oldEmbed = support.save("embed-1", true, true, LlmConnectionPurpose.EMBEDDING, "sk-2");
        LlmConnection newEmbed = support.save("embed-2", true, true, LlmConnectionPurpose.EMBEDDING, "sk-3");

        assertThat(reload(chat).getDefaultConnection()).isTrue();
        assertThat(reload(oldEmbed).getDefaultConnection()).isFalse();
        assertThat(reload(newEmbed).getDefaultConnection()).isTrue();
    }

    @Test
    void changingDefaultPurposeFromChatToBothClearsEmbeddingDefault() {
        LlmConnectionTestSupport support = new LlmConnectionTestSupport(dataManager, jdbcTemplate);
        LlmConnection chat = support.save("chat-1", true, true, LlmConnectionPurpose.CHAT, "sk-1");
        LlmConnection embed = support.save("embed-1", true, true, LlmConnectionPurpose.EMBEDDING, "sk-2");

        LlmConnection toUpdate = reload(chat);
        toUpdate.setPurpose(LlmConnectionPurpose.BOTH);
        dataManager.save(toUpdate);

        assertThat(reload(chat).getDefaultConnection()).isTrue();
        assertThat(reload(embed).getDefaultConnection()).isFalse();
    }

    @Test
    void unrelatedEditDoesNotTouchOtherDefaults() {
        LlmConnectionTestSupport support = new LlmConnectionTestSupport(dataManager, jdbcTemplate);
        LlmConnection chat = support.save("chat-1", true, true, LlmConnectionPurpose.CHAT, "sk-1");
        LlmConnection embed = support.save("embed-1", true, true, LlmConnectionPurpose.EMBEDDING, "sk-2");
        Integer embedVersionBefore = reload(embed).getVersion();

        LlmConnection toUpdate = reload(chat);
        toUpdate.setName("Renamed Chat");
        dataManager.save(toUpdate);

        assertThat(reload(embed).getVersion()).isEqualTo(embedVersionBefore);
        assertThat(reload(embed).getDefaultConnection()).isTrue();
    }

    private LlmConnection reload(LlmConnection connection) {
        return dataManager.load(LlmConnection.class).id(connection.getId()).one();
    }

    private LlmConnection loadByCode(String code) {
        return dataManager.load(LlmConnection.class)
                .query("select e from dllm_LlmConnection e where e.code = :code")
                .parameter("code", code)
                .one();
    }
}
