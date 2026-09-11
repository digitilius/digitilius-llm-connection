package online.digitilius.llmconnection.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.springframework.lang.Nullable;

public enum LlmProvider implements EnumClass<String> {

    OPENAI_COMPATIBLE("OPENAI_COMPATIBLE");

    private final String id;

    LlmProvider(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static LlmProvider fromId(String id) {
        for (LlmProvider value : values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
