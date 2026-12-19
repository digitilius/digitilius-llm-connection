// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.entity;

import io.jmix.core.annotation.Secret;
import io.jmix.core.entity.annotation.JmixGeneratedValue;
import io.jmix.core.metamodel.annotation.InstanceName;
import io.jmix.core.metamodel.annotation.JmixEntity;
import io.jmix.core.metamodel.annotation.JmixProperty;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.persistence.Version;

import java.math.BigDecimal;
import java.util.UUID;

@JmixEntity
@Table(name = "LLM_MODEL_CONNECTION", indexes = {
        @Index(name = "IDX_LLM_MODEL_CONNECTION_UNQ_CODE", columnList = "CODE", unique = true)
})
@Entity(name = "dllm_LlmConnection")
public class LlmConnection {

    @JmixGeneratedValue
    @Column(name = "ID", nullable = false)
    @Id
    private UUID id;

    @Version
    @Column(name = "VERSION", nullable = false)
    private Integer version;

    @Column(name = "CODE", nullable = false, length = 50)
    private String code;

    @InstanceName
    @Column(name = "NAME", nullable = false, length = 255)
    private String name;

    @Column(name = "ENABLED")
    private Boolean enabled;

    @Column(name = "DEFAULT_CONNECTION")
    private Boolean defaultConnection;

    @Column(name = "PROVIDER", nullable = false, length = 50)
    private String provider;

    @Column(name = "PURPOSE", nullable = false, length = 50)
    private String purpose;

    @Column(name = "BASE_URL", length = 500)
    private String baseUrl;

    @Secret
    @Column(name = "API_KEY", length = 4000)
    private String encryptedApiKey;

    @Secret
    @Transient
    @JmixProperty
    private String apiKey;

    @Column(name = "CHAT_MODEL", length = 255)
    private String chatModel;

    @Column(name = "EMBEDDING_MODEL", length = 255)
    private String embeddingModel;

    @Column(name = "TEMPERATURE", length = 16)
    private String temperature;

    @Column(name = "MAX_TOKENS")
    private Integer maxTokens;

    @Column(name = "PRICE_PER_1K", precision = 19, scale = 6)
    private BigDecimal pricePer1k;

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Integer getVersion() {
        return version;
    }

    public void setVersion(Integer version) {
        this.version = version;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Boolean getEnabled() {
        return enabled;
    }

    public void setEnabled(Boolean enabled) {
        this.enabled = enabled;
    }

    public Boolean getDefaultConnection() {
        return defaultConnection;
    }

    public void setDefaultConnection(Boolean defaultConnection) {
        this.defaultConnection = defaultConnection;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public LlmConnectionPurpose getPurpose() {
        return purpose == null ? null : LlmConnectionPurpose.fromId(purpose);
    }

    public void setPurpose(LlmConnectionPurpose purpose) {
        this.purpose = purpose == null ? null : purpose.getId();
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public String getEncryptedApiKey() {
        return encryptedApiKey;
    }

    public void setEncryptedApiKey(String encryptedApiKey) {
        this.encryptedApiKey = encryptedApiKey;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getChatModel() {
        return chatModel;
    }

    public void setChatModel(String chatModel) {
        this.chatModel = chatModel;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public void setEmbeddingModel(String embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public String getTemperature() {
        return temperature;
    }

    public void setTemperature(String temperature) {
        this.temperature = temperature;
    }

    public Integer getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(Integer maxTokens) {
        this.maxTokens = maxTokens;
    }

    public BigDecimal getPricePer1k() {
        return pricePer1k;
    }

    public void setPricePer1k(BigDecimal pricePer1k) {
        this.pricePer1k = pricePer1k;
    }
}
