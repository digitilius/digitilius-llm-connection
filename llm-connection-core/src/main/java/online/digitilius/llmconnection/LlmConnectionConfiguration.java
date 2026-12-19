// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection;

import io.jmix.core.annotation.JmixModule;
import io.jmix.data.DataConfiguration;
import io.jmix.eclipselink.EclipselinkConfiguration;
import io.jmix.security.SecurityConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

@Configuration
@ComponentScan(basePackages = "online.digitilius.llmconnection")
@ConfigurationPropertiesScan(basePackages = "online.digitilius.llmconnection")
@JmixModule(dependsOn = {
        DataConfiguration.class,
        EclipselinkConfiguration.class,
        SecurityConfiguration.class
})
@PropertySource(
        name = "online.digitilius.llmconnection",
        value = "classpath:/online/digitilius/llmconnection/module.properties"
)
public class LlmConnectionConfiguration {
}
