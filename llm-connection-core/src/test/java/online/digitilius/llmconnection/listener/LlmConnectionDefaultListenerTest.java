// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.listener;

import io.jmix.core.UnconstrainedDataManager;
import online.digitilius.llmconnection.AuthenticatedAsSystem;
import online.digitilius.llmconnection.LlmConnectionTestSupport;
import online.digitilius.llmconnection.entity.LlmConnection;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ExtendWith(AuthenticatedAsSystem.class)
class LlmConnectionDefaultListenerTest {

    @Autowired
    UnconstrainedDataManager dataManager;

    @Autowired
    org.springframework.jdbc.core.JdbcTemplate jdbcTemplate;

    @AfterEach
    void tearDown() {
        jdbcTemplate.update("delete from LLM_MODEL_CONNECTION");
    }

    @Test
    void clearsPreviousDefault() {
        LlmConnectionTestSupport support = new LlmConnectionTestSupport(dataManager, jdbcTemplate);
        LlmConnection first = support.save("first", true, true, "sk-first");
        support.save("second", true, true, "sk-second");

        LlmConnection reloadedFirst = dataManager.load(LlmConnection.class).id(first.getId()).one();
        LlmConnection reloadedSecond = dataManager.load(LlmConnection.class)
                .query("select e from dllm_LlmConnection e where e.code = :code")
                .parameter("code", "second")
                .one();

        assertThat(reloadedFirst.getDefaultConnection()).isFalse();
        assertThat(reloadedSecond.getDefaultConnection()).isTrue();
    }
}
