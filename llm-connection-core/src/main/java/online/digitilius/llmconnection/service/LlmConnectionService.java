package online.digitilius.llmconnection.service;

import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.entity.LlmProvider;
import online.digitilius.llmconnection.runtime.LlmClientAdapter;
import online.digitilius.llmconnection.runtime.LlmConnectionSnapshot;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class LlmConnectionService {

    private final List<LlmClientAdapter> adapters;

    public LlmConnectionService(List<LlmClientAdapter> adapters) {
        this.adapters = adapters;
    }

    public String chat(LlmConnectionSnapshot snapshot, String userText) {
        requirePurpose(snapshot, LlmConnectionPurpose.CHAT);
        try {
            return adapter(snapshot.provider()).chat(snapshot, userText);
        } catch (LlmConnectionException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new LlmConnectionException("chatFailed", "Chat call failed", exception);
        }
    }

    public float[] embed(LlmConnectionSnapshot snapshot, String text) {
        requirePurpose(snapshot, LlmConnectionPurpose.EMBEDDING);
        try {
            return adapter(snapshot.provider()).embed(snapshot, text);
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
        return adapter(snapshot.provider()).ping(snapshot);
    }

    private LlmClientAdapter adapter(LlmProvider provider) {
        return adapters.stream()
                .filter(adapter -> adapter.supports(provider))
                .findFirst()
                .orElseThrow(() -> new LlmConnectionException(
                        "adapterMissing",
                        "No LLM adapter for provider " + provider.getId()));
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
