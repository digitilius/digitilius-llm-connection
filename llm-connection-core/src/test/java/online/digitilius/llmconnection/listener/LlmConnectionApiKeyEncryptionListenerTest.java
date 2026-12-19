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
        assertThat(loaded.getApiKey()).isNull();
        assertThat(loaded.getEncryptedApiKey()).isEqualTo(stored);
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
        assertThat(loaded.getApiKey()).isNull();
        assertThat(resolver.resolveByCode("legacy").apiKey()).isEqualTo("sk-legacy-plain");

        loaded.setName("legacy-updated");
        dataManager.save(loaded);

        String stored = jdbcTemplate.queryForObject(
                "select API_KEY from LLM_MODEL_CONNECTION where ID = ?",
                String.class,
                saved.getId());
        assertThat(stored).startsWith(LlmApiKeyEncryptor.PREFIX);
        assertThat(resolver.resolveByCode("legacy").apiKey()).isEqualTo("sk-legacy-plain");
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
        assertThat(resolver.resolveByCode("keep").apiKey()).isEqualTo("sk-keep");
    }

    @Test
    void newKeyReplacesAndClearRemoves() {
        LlmConnectionTestSupport support = new LlmConnectionTestSupport(dataManager, jdbcTemplate);
        LlmConnection saved = support.save("replace", true, true, "sk-old");
        LlmConnection loaded = dataManager.load(LlmConnection.class).id(saved.getId()).one();
        loaded.setApiKey("sk-new");
        dataManager.save(loaded);
        assertThat(resolver.resolveByCode("replace").apiKey()).isEqualTo("sk-new");

        LlmConnection again = dataManager.load(LlmConnection.class).id(saved.getId()).one();
        again.setEncryptedApiKey(null);
        dataManager.save(again);
        assertThat(jdbcTemplate.queryForObject(
                "select API_KEY from LLM_MODEL_CONNECTION where ID = ?", String.class, saved.getId())).isNull();
        assertThat(resolver.resolveByCode("replace").apiKey()).isNull();
    }

    @Test
    void listLoadNeverExposesPlaintext() {
        LlmConnectionTestSupport support = new LlmConnectionTestSupport(dataManager, jdbcTemplate);
        support.save("a", true, true, "sk-aaa");
        support.save("b", true, false, "sk-bbb");
        assertThat(dataManager.load(LlmConnection.class).all().list())
                .allSatisfy(connection -> {
                    assertThat(connection.getApiKey()).isNull();
                    assertThat(connection.getEncryptedApiKey()).startsWith(LlmApiKeyEncryptor.PREFIX);
                });
    }

    @Test
    void typedKeyWinsInSnapshotBeforeSave() {
        LlmConnectionTestSupport support = new LlmConnectionTestSupport(dataManager, jdbcTemplate);
        LlmConnection saved = support.save("typed", true, true, "sk-stored");
        LlmConnection loaded = dataManager.load(LlmConnection.class).id(saved.getId()).one();
        assertThat(resolver.toSnapshot(loaded).apiKey()).isEqualTo("sk-stored");
        loaded.setApiKey("sk-typed");
        assertThat(resolver.toSnapshot(loaded).apiKey()).isEqualTo("sk-typed");
    }
}
