package online.digitilius.llmconnection.runtime;

public interface LlmClientAdapter {

    String providerId();

    default String defaultBaseUrl() {
        return "";
    }

    default String captionKey() {
        return "online.digitilius.llmconnection.entity/LlmProvider." + providerId();
    }

    String chat(LlmConnectionSnapshot snapshot, String userText);

    float[] embed(LlmConnectionSnapshot snapshot, String text);

    boolean ping(LlmConnectionSnapshot snapshot);
}
