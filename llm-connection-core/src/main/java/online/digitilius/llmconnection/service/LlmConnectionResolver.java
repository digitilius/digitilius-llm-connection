// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.service;

import io.jmix.core.UnconstrainedDataManager;
import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.config.LlmConnectionProperties;
import online.digitilius.llmconnection.entity.LlmConnection;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.entity.LlmProviders;
import online.digitilius.llmconnection.runtime.LlmApiKeyEncryptor;
import online.digitilius.llmconnection.runtime.LlmConnectionSnapshot;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class LlmConnectionResolver {

    private final UnconstrainedDataManager unconstrainedDataManager;
    private final LlmConnectionProperties properties;
    private final LlmApiKeyEncryptor encryptor;

    public LlmConnectionResolver(UnconstrainedDataManager unconstrainedDataManager,
                                 LlmConnectionProperties properties,
                                 LlmApiKeyEncryptor encryptor) {
        this.unconstrainedDataManager = unconstrainedDataManager;
        this.properties = properties;
        this.encryptor = encryptor;
    }

    public LlmConnectionSnapshot resolveDefault() {
        List<LlmConnection> defaults = unconstrainedDataManager.load(LlmConnection.class)
                .query("select e from dllm_LlmConnection e where e.defaultConnection = true and e.enabled = true")
                .list();
        if (defaults.size() > 1) {
            throw new LlmConnectionException("multipleDefaults", "More than one default LLM connection is enabled");
        }
        if (defaults.size() == 1) {
            return toSnapshot(defaults.get(0));
        }
        List<LlmConnection> enabled = unconstrainedDataManager.load(LlmConnection.class)
                .query("select e from dllm_LlmConnection e where e.enabled = true order by e.code")
                .maxResults(2)
                .list();
        if (enabled.size() == 1) {
            return toSnapshot(enabled.get(0));
        }
        if (enabled.size() > 1) {
            throw new LlmConnectionException("defaultRequired", "Mark one enabled LLM connection as default");
        }
        return environmentSnapshot();
    }

    public LlmConnectionSnapshot resolve(UUID id) {
        LlmConnection connection = unconstrainedDataManager.load(LlmConnection.class)
                .id(id)
                .optional()
                .orElseThrow(() -> new LlmConnectionException("connectionNotFound", "LLM connection was not found"));
        if (!Boolean.TRUE.equals(connection.getEnabled())) {
            throw new LlmConnectionException("connectionDisabled", "LLM connection is disabled");
        }
        return toSnapshot(connection);
    }

    public LlmConnectionSnapshot resolveByCode(String code) {
        LlmConnection connection = unconstrainedDataManager.load(LlmConnection.class)
                .query("select e from dllm_LlmConnection e where e.code = :code")
                .parameter("code", code)
                .optional()
                .orElseThrow(() -> new LlmConnectionException("connectionNotFound", "LLM connection was not found"));
        if (!Boolean.TRUE.equals(connection.getEnabled())) {
            throw new LlmConnectionException("connectionDisabled", "LLM connection is disabled");
        }
        return toSnapshot(connection);
    }

    public LlmConnectionSnapshot environmentSnapshot() {
        if (!properties.hasApiKey()) {
            throw new LlmConnectionException("notConfigured", "No LLM connection and no digitilius.llm.api-key");
        }
        return new LlmConnectionSnapshot(
                null,
                "env",
                LlmProviders.OPENAI_COMPATIBLE,
                LlmConnectionPurpose.BOTH,
                properties.getBaseUrl(),
                properties.getApiKey(),
                properties.getChatModel(),
                properties.getEmbeddingModel(),
                null,
                null,
                null,
                true);
    }

    public LlmConnectionSnapshot toSnapshot(LlmConnection connection) {
        return new LlmConnectionSnapshot(
                connection.getId(),
                connection.getCode(),
                connection.getProvider() == null || connection.getProvider().isBlank()
                        ? LlmProviders.OPENAI_COMPATIBLE
                        : connection.getProvider(),
                connection.getPurpose() == null ? LlmConnectionPurpose.BOTH : connection.getPurpose(),
                connection.getBaseUrl(),
                apiKey(connection),
                connection.getChatModel(),
                connection.getEmbeddingModel(),
                connection.getTemperature(),
                connection.getMaxTokens(),
                connection.getPricePer1k(),
                false);
    }

    /**
     * Plaintext key for a snapshot: a key typed but not yet saved wins, otherwise the stored value is decrypted.
     * This is the only place where a stored key is decrypted.
     */
    private String apiKey(LlmConnection connection) {
        String typed = connection.getApiKey();
        if (typed != null && !typed.isBlank()) {
            return typed.trim();
        }
        return encryptor.decrypt(connection.getEncryptedApiKey());
    }
}
