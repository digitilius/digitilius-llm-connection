// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.entity;

import io.jmix.core.metamodel.datatype.EnumClass;
import org.springframework.lang.Nullable;

public enum LlmConnectionPurpose implements EnumClass<String> {

    CHAT("CHAT"),
    EMBEDDING("EMBEDDING"),
    BOTH("BOTH");

    private final String id;

    LlmConnectionPurpose(String id) {
        this.id = id;
    }

    @Override
    public String getId() {
        return id;
    }

    @Nullable
    public static LlmConnectionPurpose fromId(String id) {
        for (LlmConnectionPurpose value : values()) {
            if (value.getId().equals(id)) {
                return value;
            }
        }
        return null;
    }
}
