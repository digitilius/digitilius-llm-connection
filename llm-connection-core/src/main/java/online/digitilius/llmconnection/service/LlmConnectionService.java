package online.digitilius.llmconnection.service;

import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.runtime.LlmConnectionSnapshot;
import online.digitilius.llmconnection.runtime.OpenAiCompatibleClientFactory;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
public class LlmConnectionService {

    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(4))
            .build();

    private final LlmConnectionResolver resolver;
    private final OpenAiCompatibleClientFactory clientFactory;

    public LlmConnectionService(LlmConnectionResolver resolver,
                                OpenAiCompatibleClientFactory clientFactory) {
        this.resolver = resolver;
        this.clientFactory = clientFactory;
    }

    public String chat(LlmConnectionSnapshot snapshot, String userText) {
        requirePurpose(snapshot, LlmConnectionPurpose.CHAT);
        try {
            ChatResponse response = clientFactory.chatModel(snapshot)
                    .call(new Prompt(new UserMessage(userText == null ? "" : userText)));
            if (response == null || response.getResult() == null || response.getResult().getOutput() == null) {
                throw new LlmConnectionException("emptyResponse", "Model returned an empty chat response");
            }
            return response.getResult().getOutput().getText();
        } catch (LlmConnectionException exception) {
            throw exception;
        } catch (RuntimeException exception) {
            throw new LlmConnectionException("chatFailed", "Chat call failed", exception);
        }
    }

    public float[] embed(LlmConnectionSnapshot snapshot, String text) {
        requirePurpose(snapshot, LlmConnectionPurpose.EMBEDDING);
        try {
            float[] vector = clientFactory.embeddingModel(snapshot).embed(text == null ? "" : text);
            return vector == null ? new float[0] : vector;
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
        if (snapshot.apiKey() == null || snapshot.apiKey().isBlank()) {
            return false;
        }
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(OpenAiCompatibleClientFactory.modelsUrl(snapshot.baseUrl())))
                    .timeout(Duration.ofSeconds(4))
                    .header("Authorization", "Bearer " + snapshot.apiKey())
                    .GET()
                    .build();
            HttpResponse<Void> response = HTTP.send(request, HttpResponse.BodyHandlers.discarding());
            return response.statusCode() >= 200 && response.statusCode() < 300;
        } catch (Exception exception) {
            return false;
        }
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
