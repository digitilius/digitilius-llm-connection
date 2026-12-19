// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.config.LlmConnectionProperties;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;

import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

@Component
public class LlmApiKeyEncryptor {

    public static final String PREFIX = "enc:v1:";

    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;

    private final LlmConnectionProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();

    public LlmApiKeyEncryptor(LlmConnectionProperties properties) {
        this.properties = properties;
    }

    public boolean isEncrypted(@Nullable String value) {
        return value != null && value.startsWith(PREFIX);
    }

    @Nullable
    public String encrypt(@Nullable String plaintext) {
        if (plaintext == null || plaintext.isBlank()) {
            return plaintext;
        }
        if (isEncrypted(plaintext)) {
            return plaintext;
        }
        requirePassword();
        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            secureRandom.nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, secretKey(), new GCMParameterSpec(GCM_TAG_LENGTH, iv));
            byte[] cipherText = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
            ByteBuffer buffer = ByteBuffer.allocate(iv.length + cipherText.length);
            buffer.put(iv);
            buffer.put(cipherText);
            return PREFIX + Base64.getEncoder().encodeToString(buffer.array());
        } catch (LlmConnectionException e) {
            throw e;
        } catch (Exception e) {
            throw new LlmConnectionException("encryptionFailed", "Could not encrypt the LLM API key", e);
        }
    }

    @Nullable
    public String decrypt(@Nullable String stored) {
        if (stored == null || stored.isBlank() || !isEncrypted(stored)) {
            return stored;
        }
        requirePassword();
        try {
            byte[] payload = Base64.getDecoder().decode(stored.substring(PREFIX.length()));
            ByteBuffer buffer = ByteBuffer.wrap(payload);
            byte[] iv = new byte[GCM_IV_LENGTH];
            buffer.get(iv);
            byte[] cipherText = new byte[buffer.remaining()];
            buffer.get(cipherText);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, secretKey(), new GCMParameterSpec(GCM_TAG_LENGTH, iv));
            return new String(cipher.doFinal(cipherText), StandardCharsets.UTF_8);
        } catch (LlmConnectionException e) {
            throw e;
        } catch (Exception e) {
            throw new LlmConnectionException("decryptionFailed", "Could not decrypt the LLM API key", e);
        }
    }

    /**
     * Whether an encryption password is configured.
     */
    public boolean canEncrypt() {
        return properties.hasEncryptionPassword();
    }

    private void requirePassword() {
        if (!properties.hasEncryptionPassword()) {
            throw new LlmConnectionException(
                    "encryptionPasswordRequired",
                    "Set digitilius.llm.encryption-password before saving an LLM API key");
        }
    }

    private SecretKey secretKey() throws Exception {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        byte[] key = digest.digest(properties.getEncryptionPassword().getBytes(StandardCharsets.UTF_8));
        return new SecretKeySpec(key, "AES");
    }
}
