// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.listener;

import io.jmix.core.event.EntityLoadingEvent;
import io.jmix.core.event.EntitySavingEvent;
import online.digitilius.llmconnection.entity.LlmConnection;
import online.digitilius.llmconnection.runtime.LlmApiKeyEncryptor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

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
        if (plaintext == null || plaintext.isBlank()) {
            return;
        }
        connection.setEncryptedApiKey(encryptor.encrypt(plaintext));
    }

    @EventListener
    public void onLlmConnectionLoading(EntityLoadingEvent<LlmConnection> event) {
        LlmConnection connection = event.getEntity();
        String stored = connection.getEncryptedApiKey();
        connection.setApiKey(encryptor.decrypt(stored));
    }
}
