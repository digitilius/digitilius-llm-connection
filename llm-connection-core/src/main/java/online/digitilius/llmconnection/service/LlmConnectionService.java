// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.service;

import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.runtime.LlmChatResult;
import online.digitilius.llmconnection.runtime.LlmConnectionSnapshot;
import online.digitilius.llmconnection.runtime.LlmProviderRegistry;
import online.digitilius.llmconnection.runtime.LlmStreamChunk;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class LlmConnectionService {

    private static final Pattern KEY_LIKE = Pattern.compile("(sk-|xai-|gsk_)[A-Za-z0-9_\\-]{6,}");
    private static final Pattern BEARER = Pattern.compile("(?i)(bearer\\s+)[^\\s\"']+");

    private final LlmProviderRegistry providerRegistry;
    @Nullable
    private final LlmConnectionResolver resolver;

    public LlmConnectionService(LlmProviderRegistry providerRegistry) {
        this(providerRegistry, null);
    }

    @Autowired
    public LlmConnectionService(LlmProviderRegistry providerRegistry, LlmConnectionResolver resolver) {
        this.providerRegistry = providerRegistry;
        this.resolver = resolver;
    }

    public String chat(String userPrompt) {
        return chat(requireResolver().resolveDefault(LlmConnectionPurpose.CHAT), userPrompt);
    }

    public String chat(UUID id, String userPrompt) {
        return chat(requireResolver().resolve(id), userPrompt);
    }

    public String chatByCode(String code, String userPrompt) {
        return chat(requireResolver().resolveByCode(code), userPrompt);
    }

    public String chat(LlmConnectionSnapshot snapshot, String userText) {
        requirePurpose(snapshot, LlmConnectionPurpose.CHAT);
        try {
            return providerRegistry.require(snapshot.provider()).chat(snapshot, userText);
        } catch (LlmConnectionException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new LlmConnectionException("chatFailed",
                    "Chat call failed: " + describeFailure(exception, snapshot.apiKey()), exception);
        }
    }

    public LlmChatResult chatWithResult(String userPrompt) {
        return chatWithResult((String) null, userPrompt);
    }

    public LlmChatResult chatWithResult(@Nullable String systemPrompt, String userPrompt) {
        return chatWithResult(requireResolver().resolveDefault(LlmConnectionPurpose.CHAT), systemPrompt, userPrompt);
    }

    public LlmChatResult chatWithResult(UUID id, @Nullable String systemPrompt, String userPrompt) {
        return chatWithResult(requireResolver().resolve(id), systemPrompt, userPrompt);
    }

    public LlmChatResult chatWithResultByCode(String code, @Nullable String systemPrompt, String userPrompt) {
        return chatWithResult(requireResolver().resolveByCode(code), systemPrompt, userPrompt);
    }

    public LlmChatResult chatWithResult(LlmConnectionSnapshot snapshot,
                                        @Nullable String systemPrompt,
                                        String userPrompt) {
        requirePurpose(snapshot, LlmConnectionPurpose.CHAT);
        try {
            return providerRegistry.require(snapshot.provider()).chatWithResult(snapshot, systemPrompt, userPrompt);
        } catch (LlmConnectionException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new LlmConnectionException("chatFailed",
                    "Chat call failed: " + describeFailure(exception, snapshot.apiKey()), exception);
        }
    }

    public Flux<String> stream(String userPrompt) {
        return stream((String) null, userPrompt);
    }

    public Flux<String> stream(@Nullable String systemPrompt, String userPrompt) {
        return Flux.defer(() -> stream(requireResolver().resolveDefault(LlmConnectionPurpose.CHAT), systemPrompt, userPrompt));
    }

    public Flux<String> stream(UUID id, @Nullable String systemPrompt, String userPrompt) {
        return Flux.defer(() -> stream(requireResolver().resolve(id), systemPrompt, userPrompt));
    }

    public Flux<String> streamByCode(String code, @Nullable String systemPrompt, String userPrompt) {
        return Flux.defer(() -> stream(requireResolver().resolveByCode(code), systemPrompt, userPrompt));
    }

    public Flux<String> stream(LlmConnectionSnapshot snapshot,
                               @Nullable String systemPrompt,
                               String userPrompt) {
        requirePurpose(snapshot, LlmConnectionPurpose.CHAT);
        try {
            return providerRegistry.require(snapshot.provider())
                    .stream(snapshot, systemPrompt, userPrompt)
                    .onErrorMap(
                            ex -> !(ex instanceof LlmConnectionException),
                            ex -> new LlmConnectionException("chatFailed",
                                    "Chat stream failed: " + describeFailure(ex, snapshot.apiKey()), ex));
        } catch (LlmConnectionException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new LlmConnectionException("chatFailed",
                    "Chat stream failed: " + describeFailure(exception, snapshot.apiKey()), exception);
        }
    }

    public Flux<LlmStreamChunk> streamWithUsage(String userPrompt) {
        return streamWithUsage((String) null, userPrompt);
    }

    public Flux<LlmStreamChunk> streamWithUsage(@Nullable String systemPrompt, String userPrompt) {
        return Flux.defer(() -> streamWithUsage(
                requireResolver().resolveDefault(LlmConnectionPurpose.CHAT), systemPrompt, userPrompt));
    }

    public Flux<LlmStreamChunk> streamWithUsage(UUID id, @Nullable String systemPrompt, String userPrompt) {
        return Flux.defer(() -> streamWithUsage(requireResolver().resolve(id), systemPrompt, userPrompt));
    }

    public Flux<LlmStreamChunk> streamWithUsageByCode(String code, @Nullable String systemPrompt, String userPrompt) {
        return Flux.defer(() -> streamWithUsage(requireResolver().resolveByCode(code), systemPrompt, userPrompt));
    }

    public Flux<LlmStreamChunk> streamWithUsage(LlmConnectionSnapshot snapshot,
                                                @Nullable String systemPrompt,
                                                String userPrompt) {
        requirePurpose(snapshot, LlmConnectionPurpose.CHAT);
        try {
            return providerRegistry.require(snapshot.provider())
                    .streamWithUsage(snapshot, systemPrompt, userPrompt)
                    .onErrorMap(
                            ex -> !(ex instanceof LlmConnectionException),
                            ex -> new LlmConnectionException("chatFailed",
                                    "Chat stream failed: " + describeFailure(ex, snapshot.apiKey()), ex));
        } catch (LlmConnectionException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new LlmConnectionException("chatFailed",
                    "Chat stream failed: " + describeFailure(exception, snapshot.apiKey()), exception);
        }
    }

    public float[] embed(String text) {
        return embed(requireResolver().resolveDefault(LlmConnectionPurpose.EMBEDDING), text);
    }

    public float[] embed(UUID id, String text) {
        return embed(requireResolver().resolve(id), text);
    }

    public float[] embedByCode(String code, String text) {
        return embed(requireResolver().resolveByCode(code), text);
    }

    public float[] embed(LlmConnectionSnapshot snapshot, String text) {
        requirePurpose(snapshot, LlmConnectionPurpose.EMBEDDING);
        try {
            return providerRegistry.require(snapshot.provider()).embed(snapshot, text);
        } catch (LlmConnectionException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new LlmConnectionException("embedFailed",
                    "Embedding call failed: " + describeFailure(exception, snapshot.apiKey()), exception);
        }
    }

    public String testChat(LlmConnectionSnapshot snapshot) {
        return chat(snapshot, "Reply with the word ok.");
    }

    public float[] testEmbed(LlmConnectionSnapshot snapshot) {
        return embed(snapshot, "ok");
    }

    /**
     * Returns {@code true} when the provider answers its models endpoint. Never throws:
     * an unknown provider or any other failure counts as down.
     */
    public boolean ping(LlmConnectionSnapshot snapshot) {
        try {
            return providerRegistry.require(snapshot.provider()).ping(snapshot);
        } catch (RuntimeException exception) {
            return false;
        }
    }

    public static void requirePurpose(LlmConnectionSnapshot snapshot, LlmConnectionPurpose required) {
        LlmConnectionPurpose purpose = snapshot.purpose();
        if (purpose == null || purpose == LlmConnectionPurpose.BOTH || purpose == required) {
            return;
        }
        throw new LlmConnectionException(
                "purposeMismatch",
                "Connection purpose does not allow " + required.getId());
    }

    /**
     * Root-cause message of a failure, with the API key and key-like tokens masked.
     */
    public static String describeFailure(Throwable failure, @Nullable String apiKey) {
        Throwable root = failure;
        String message = null;
        for (Throwable current = failure; current != null; current = current.getCause()) {
            root = current;
            if (current.getMessage() != null && !current.getMessage().isBlank()) {
                message = current.getMessage();
            }
            if (current.getCause() == current) {
                break;
            }
        }
        String text = message == null ? root.getClass().getSimpleName() : message;
        if (root.getMessage() == null || root.getMessage().isBlank()) {
            text = root.getClass().getSimpleName() + (message == null ? "" : ": " + message);
        }
        return sanitize(text, apiKey);
    }

    public static String sanitize(@Nullable String text, @Nullable String apiKey) {
        if (text == null) {
            return "";
        }
        String result = text;
        if (apiKey != null && !apiKey.isBlank()) {
            result = result.replace(apiKey.trim(), LlmConnectionSnapshot.REDACTED);
        }
        result = BEARER.matcher(result).replaceAll("$1" + LlmConnectionSnapshot.REDACTED);
        result = KEY_LIKE.matcher(result).replaceAll(LlmConnectionSnapshot.REDACTED);
        if (result.length() > 500) {
            result = result.substring(0, 500) + "…";
        }
        return result;
    }

    private LlmConnectionResolver requireResolver() {
        if (resolver == null) {
            throw new IllegalStateException("LlmConnectionResolver is not configured on LlmConnectionService");
        }
        return resolver;
    }
}
