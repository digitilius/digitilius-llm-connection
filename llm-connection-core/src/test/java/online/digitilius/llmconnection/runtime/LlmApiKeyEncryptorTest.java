// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.config.LlmConnectionProperties;
import org.junit.jupiter.api.Test;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LlmApiKeyEncryptorTest {

    private static LlmApiKeyEncryptor encryptor(String password) {
        LlmConnectionProperties properties = new LlmConnectionProperties();
        properties.setEncryptionPassword(password);
        return new LlmApiKeyEncryptor(properties);
    }

    @Test
    void roundTripUsesRandomIv() {
        LlmApiKeyEncryptor encryptor = encryptor("pw");
        String a = encryptor.encrypt("sk-1");
        String b = encryptor.encrypt("sk-1");
        assertThat(a).startsWith(LlmApiKeyEncryptor.PREFIX).isNotEqualTo(b);
        assertThat(encryptor.decrypt(a)).isEqualTo("sk-1");
        assertThat(encryptor.encrypt(a)).isEqualTo(a);
    }

    @Test
    void missingPasswordIsReported() {
        LlmApiKeyEncryptor encryptor = encryptor(null);
        assertThat(encryptor.canEncrypt()).isFalse();
        assertThatThrownBy(() -> encryptor.encrypt("sk-1"))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("encryptionPasswordRequired");
        assertThatThrownBy(() -> encryptor.decrypt(encryptor("pw").encrypt("sk-1")))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("encryptionPasswordRequired");
        assertThat(encryptor.decrypt("legacy-plain")).isEqualTo("legacy-plain");
    }

    @Test
    void tamperedOrWrongPasswordFails() {
        String cipher = encryptor("pw").encrypt("sk-1");
        byte[] raw = Base64.getDecoder().decode(cipher.substring(LlmApiKeyEncryptor.PREFIX.length()));
        raw[raw.length - 1] ^= 1;
        String tampered = LlmApiKeyEncryptor.PREFIX + Base64.getEncoder().encodeToString(raw);
        assertThatThrownBy(() -> encryptor("pw").decrypt(tampered))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("decryptionFailed");
        assertThatThrownBy(() -> encryptor("other").decrypt(cipher))
                .extracting(e -> ((LlmConnectionException) e).getCode()).isEqualTo("decryptionFailed");
    }
}
