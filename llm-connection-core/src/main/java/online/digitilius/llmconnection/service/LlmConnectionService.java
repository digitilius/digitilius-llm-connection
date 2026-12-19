// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.service;

import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.runtime.LlmProviderRegistry;
import online.digitilius.llmconnection.runtime.LlmConnectionSnapshot;
import org.springframework.stereotype.Service;

@Service
public class LlmConnectionService {

    private final LlmProviderRegistry providerRegistry;

    public LlmConnectionService(LlmProviderRegistry providerRegistry) {
        this.providerRegistry = providerRegistry;
    }

    public String chat(LlmConnectionSnapshot snapshot, String userText) {
        requirePurpose(snapshot, LlmConnectionPurpose.CHAT);
        try {
            return providerRegistry.require(snapshot.provider()).chat(snapshot, userText);
        } catch (LlmConnectionException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new LlmConnectionException("chatFailed", "Chat call failed", exception);
        }
    }

    public float[] embed(LlmConnectionSnapshot snapshot, String text) {
        requirePurpose(snapshot, LlmConnectionPurpose.EMBEDDING);
        try {
            return providerRegistry.require(snapshot.provider()).embed(snapshot, text);
        } catch (LlmConnectionException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new LlmConnectionException("embedFailed", "Embedding call failed", exception);
        }
    }

    public String testChat(LlmConnectionSnapshot snapshot) {
        return chat(snapshot, "Reply with the word ok.");
    }

    public float[] testEmbed(LlmConnectionSnapshot snapshot) {
        return embed(snapshot, "ok");
    }

    public boolean ping(LlmConnectionSnapshot snapshot) {
        return providerRegistry.require(snapshot.provider()).ping(snapshot);
    }

    private static void requirePurpose(LlmConnectionSnapshot snapshot, LlmConnectionPurpose required) {
        LlmConnectionPurpose purpose = snapshot.purpose();
        if (purpose == LlmConnectionPurpose.BOTH || purpose == required) {
            return;
        }
        throw new LlmConnectionException(
                "purposeMismatch",
                "Connection purpose does not allow " + required.getId());
    }
}
