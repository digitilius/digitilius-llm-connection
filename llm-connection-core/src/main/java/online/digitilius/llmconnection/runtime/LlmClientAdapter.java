package online.digitilius.llmconnection.runtime;

import online.digitilius.llmconnection.entity.LlmProvider;

public interface LlmClientAdapter {

    boolean supports(LlmProvider provider);

    String chat(LlmConnectionSnapshot snapshot, String userText);

    float[] embed(LlmConnectionSnapshot snapshot, String text);

    boolean ping(LlmConnectionSnapshot snapshot);
}
