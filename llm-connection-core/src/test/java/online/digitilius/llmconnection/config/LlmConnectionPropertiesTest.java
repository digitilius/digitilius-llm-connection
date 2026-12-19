// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.config;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class LlmConnectionPropertiesTest {

    @Test
    void hasSensibleDefaults() {
        LlmConnectionProperties props = new LlmConnectionProperties();
        assertThat(props.getTimeout().getConnect()).isEqualTo(Duration.ofSeconds(10));
        assertThat(props.getTimeout().getRead()).isEqualTo(Duration.ofSeconds(60));
        assertThat(props.getTimeout().getPing()).isEqualTo(Duration.ofSeconds(4));
        assertThat(props.getRetry().getMaxAttempts()).isEqualTo(2);
        assertThat(props.getRetry().getInitialBackoff()).isEqualTo(Duration.ofMillis(500));
    }

    @Test
    void validatesTimeoutAndRetrySettings() {
        LlmConnectionProperties props = new LlmConnectionProperties();
        assertThatThrownBy(() -> props.getTimeout().setConnect(Duration.ZERO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> props.getTimeout().setRead(Duration.ofSeconds(-1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> props.getTimeout().setPing(null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> props.getRetry().setMaxAttempts(0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> props.getRetry().setInitialBackoff(Duration.ofMillis(-10)))
                .isInstanceOf(IllegalArgumentException.class);

        props.getRetry().setMaxAttempts(1);
        props.getRetry().setInitialBackoff(Duration.ZERO);
        assertThat(props.getRetry().getMaxAttempts()).isEqualTo(1);
        assertThat(props.getRetry().getInitialBackoff()).isEqualTo(Duration.ZERO);
    }
}
