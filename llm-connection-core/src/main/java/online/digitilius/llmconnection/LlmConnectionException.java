// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection;

public class LlmConnectionException extends RuntimeException {

    private final String code;

    public LlmConnectionException(String code, String message) {
        super(message);
        this.code = code;
    }

    public LlmConnectionException(String code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
