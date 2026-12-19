// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection;

import io.jmix.core.UnconstrainedDataManager;
import online.digitilius.llmconnection.entity.LlmConnection;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.entity.LlmProviders;
import org.springframework.jdbc.core.JdbcTemplate;

public final class LlmConnectionTestSupport {

    private final UnconstrainedDataManager dataManager;
    private final JdbcTemplate jdbcTemplate;

    public LlmConnectionTestSupport(UnconstrainedDataManager dataManager, JdbcTemplate jdbcTemplate) {
        this.dataManager = dataManager;
        this.jdbcTemplate = jdbcTemplate;
    }

    public LlmConnection save(String code, boolean enabled, boolean defaultConnection, String apiKey) {
        return save(code, enabled, defaultConnection, LlmConnectionPurpose.BOTH, apiKey);
    }

    public LlmConnection save(String code,
                              boolean enabled,
                              boolean defaultConnection,
                              LlmConnectionPurpose purpose,
                              String apiKey) {
        LlmConnection connection = dataManager.create(LlmConnection.class);
        connection.setCode(code);
        connection.setName(code);
        connection.setEnabled(enabled);
        connection.setDefaultConnection(defaultConnection);
        connection.setProvider(LlmProviders.OPENAI_COMPATIBLE);
        connection.setPurpose(purpose);
        connection.setBaseUrl("https://api.openai.com");
        connection.setApiKey(apiKey);
        connection.setChatModel("gpt-4o-mini");
        connection.setEmbeddingModel("text-embedding-3-small");
        return dataManager.save(connection);
    }

    public void tearDown() {
        jdbcTemplate.update("delete from LLM_MODEL_CONNECTION");
    }
}
