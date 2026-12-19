// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.listener;

import io.jmix.core.event.EntitySavingEvent;
import online.digitilius.llmconnection.entity.LlmConnection;
import online.digitilius.llmconnection.runtime.LlmApiKeyEncryptor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Encrypts a newly entered API key on save. Loading never decrypts: the plaintext key is produced
 * only by {@link online.digitilius.llmconnection.service.LlmConnectionResolver} when it builds a snapshot,
 * so it is never sent to the browser.
 */
@Component
public class LlmConnectionApiKeyEncryptionListener {

    private final LlmApiKeyEncryptor encryptor;

    public LlmConnectionApiKeyEncryptionListener(LlmApiKeyEncryptor encryptor) {
        this.encryptor = encryptor;
    }

    @EventListener
    public void onLlmConnectionSaving(EntitySavingEvent<LlmConnection> event) {
        LlmConnection connection = event.getEntity();
        String plaintext = connection.getApiKey();
        if (plaintext != null && !plaintext.isBlank()) {
            connection.setEncryptedApiKey(encryptor.encrypt(plaintext.trim()));
            connection.setApiKey(null);
            return;
        }
        String stored = connection.getEncryptedApiKey();
        if (stored != null && !stored.isBlank() && !encryptor.isEncrypted(stored) && encryptor.canEncrypt()) {
            // legacy plaintext row: encrypt it on the next save
            connection.setEncryptedApiKey(encryptor.encrypt(stored));
        }
    }
}
