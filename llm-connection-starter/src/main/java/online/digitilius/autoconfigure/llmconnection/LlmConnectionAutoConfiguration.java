package online.digitilius.autoconfigure.llmconnection;

import online.digitilius.llmconnection.LlmConnectionConfiguration;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.context.annotation.Import;

@AutoConfiguration
@Import(LlmConnectionConfiguration.class)
public class LlmConnectionAutoConfiguration {
}
