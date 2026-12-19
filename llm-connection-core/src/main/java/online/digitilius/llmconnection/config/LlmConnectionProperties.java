// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties(prefix = "digitilius.llm")
public class LlmConnectionProperties {

    private String apiKey = "";
    private String encryptionPassword = "";
    private String baseUrl = "https://api.openai.com";
    private String chatModel = "gpt-4o-mini";
    private String embeddingModel = "text-embedding-3-small";
    private Timeout timeout = new Timeout();
    private Retry retry = new Retry();

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getEncryptionPassword() {
        return encryptionPassword;
    }

    public void setEncryptionPassword(String encryptionPassword) {
        this.encryptionPassword = encryptionPassword;
    }

    public boolean hasEncryptionPassword() {
        return encryptionPassword != null && !encryptionPassword.isBlank();
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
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

    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }

    public Timeout getTimeout() {
        return timeout;
    }

    public void setTimeout(Timeout timeout) {
        this.timeout = timeout == null ? new Timeout() : timeout;
    }

    public Retry getRetry() {
        return retry;
    }

    public void setRetry(Retry retry) {
        this.retry = retry == null ? new Retry() : retry;
    }

    public static class Timeout {

        private Duration connect = Duration.ofSeconds(10);
        private Duration read = Duration.ofSeconds(60);
        private Duration ping = Duration.ofSeconds(4);

        public Duration getConnect() {
            return connect;
        }

        public void setConnect(Duration connect) {
            this.connect = requirePositive(connect, "digitilius.llm.timeout.connect");
        }

        public Duration getRead() {
            return read;
        }

        public void setRead(Duration read) {
            this.read = requirePositive(read, "digitilius.llm.timeout.read");
        }

        public Duration getPing() {
            return ping;
        }

        public void setPing(Duration ping) {
            this.ping = requirePositive(ping, "digitilius.llm.timeout.ping");
        }

        private static Duration requirePositive(Duration value, String propertyName) {
            if (value == null || value.isZero() || value.isNegative()) {
                throw new IllegalArgumentException(propertyName + " must be positive");
            }
            return value;
        }
    }

    public static class Retry {

        private int maxAttempts = 2;
        private Duration initialBackoff = Duration.ofMillis(500);

        public int getMaxAttempts() {
            return maxAttempts;
        }

        public void setMaxAttempts(int maxAttempts) {
            if (maxAttempts < 1) {
                throw new IllegalArgumentException("digitilius.llm.retry.max-attempts must be at least 1");
            }
            this.maxAttempts = maxAttempts;
        }

        public Duration getInitialBackoff() {
            return initialBackoff;
        }

        public void setInitialBackoff(Duration initialBackoff) {
            if (initialBackoff == null || initialBackoff.isNegative()) {
                throw new IllegalArgumentException("digitilius.llm.retry.initial-backoff must not be negative");
            }
            this.initialBackoff = initialBackoff;
        }
    }
}
