package online.digitilius.autoconfigure.llmconnection.flowui;

import online.digitilius.llmconnection.flowui.LlmConnectionFlowuiConfiguration;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Import;

@AutoConfiguration
@Import(LlmConnectionFlowuiConfiguration.class)
public class LlmConnectionFlowuiAutoConfiguration {
}
