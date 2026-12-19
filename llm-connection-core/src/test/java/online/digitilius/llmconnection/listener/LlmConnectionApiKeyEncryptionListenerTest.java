// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.listener;

import io.jmix.core.UnconstrainedDataManager;
import online.digitilius.llmconnection.AuthenticatedAsSystem;
import online.digitilius.llmconnection.LlmConnectionTestSupport;
import online.digitilius.llmconnection.entity.LlmConnection;
import online.digitilius.llmconnection.runtime.LlmApiKeyEncryptor;
import online.digitilius.llmconnection.service.LlmConnectionResolver;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ExtendWith(AuthenticatedAsSystem.class)
class LlmConnectionApiKeyEncryptionListenerTest {

    @Autowired
    UnconstrainedDataManager dataManager;

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Autowired
    LlmConnectionResolver resolver;

    @AfterEach
    void tearDown() {
        jdbcTemplate.update("delete from LLM_MODEL_CONNECTION");
    }

    @Test
    void storesCiphertextAndExposesPlaintext() {
        LlmConnectionTestSupport support = new LlmConnectionTestSupport(dataManager, jdbcTemplate);
        LlmConnection saved = support.save("secure", true, true, "sk-secret");

        String stored = jdbcTemplate.queryForObject(
                "select API_KEY from LLM_MODEL_CONNECTION where ID = ?",
                String.class,
                saved.getId());
        assertThat(stored).startsWith(LlmApiKeyEncryptor.PREFIX);
        assertThat(stored).doesNotContain("sk-secret");

        LlmConnection loaded = dataManager.load(LlmConnection.class).id(saved.getId()).one();
        assertThat(loaded.getApiKey()).isEqualTo("sk-secret");
        assertThat(resolver.resolveDefault().apiKey()).isEqualTo("sk-secret");
    }

    @Test
    void readsLegacyPlaintextAndEncryptsOnNextSave() {
        LlmConnectionTestSupport support = new LlmConnectionTestSupport(dataManager, jdbcTemplate);
        LlmConnection saved = support.save("legacy", true, true, "sk-legacy");
        jdbcTemplate.update(
                "update LLM_MODEL_CONNECTION set API_KEY = ? where ID = ?",
                "sk-legacy-plain",
                saved.getId());

        LlmConnection loaded = dataManager.load(LlmConnection.class).id(saved.getId()).one();
        assertThat(loaded.getApiKey()).isEqualTo("sk-legacy-plain");
        assertThat(resolver.resolveByCode("legacy").apiKey()).isEqualTo("sk-legacy-plain");

        loaded.setName("legacy-updated");
        dataManager.save(loaded);

        String stored = jdbcTemplate.queryForObject(
                "select API_KEY from LLM_MODEL_CONNECTION where ID = ?",
                String.class,
                saved.getId());
        assertThat(stored).startsWith(LlmApiKeyEncryptor.PREFIX);
        assertThat(dataManager.load(LlmConnection.class).id(saved.getId()).one().getApiKey())
                .isEqualTo("sk-legacy-plain");
    }

    @Test
    void keepsExistingCipherWhenPlaintextBlank() {
        LlmConnectionTestSupport support = new LlmConnectionTestSupport(dataManager, jdbcTemplate);
        LlmConnection saved = support.save("keep", true, true, "sk-keep");
        LlmConnection loaded = dataManager.load(LlmConnection.class).id(saved.getId()).one();
        loaded.setApiKey(null);
        loaded.setName("keep-updated");
        dataManager.save(loaded);

        UUID id = saved.getId();
        String stored = jdbcTemplate.queryForObject(
                "select API_KEY from LLM_MODEL_CONNECTION where ID = ?",
                String.class,
                id);
        assertThat(stored).startsWith(LlmApiKeyEncryptor.PREFIX);
        assertThat(dataManager.load(LlmConnection.class).id(id).one().getApiKey()).isEqualTo("sk-keep");
    }
}
