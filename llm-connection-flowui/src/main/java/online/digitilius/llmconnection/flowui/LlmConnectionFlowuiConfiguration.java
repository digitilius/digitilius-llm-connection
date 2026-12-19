// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.flowui;

import io.jmix.core.annotation.JmixModule;
import io.jmix.core.impl.scanning.AnnotationScanMetadataReaderFactory;
import io.jmix.flowui.FlowuiConfiguration;
import io.jmix.flowui.sys.ViewControllersConfiguration;
import online.digitilius.llmconnection.LlmConnectionConfiguration;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.PropertySource;

import java.util.List;

@Configuration
@ComponentScan(basePackages = "online.digitilius.llmconnection.flowui")
@JmixModule(
        id = "online.digitilius.llmconnection.flowui",
        dependsOn = {
                LlmConnectionConfiguration.class,
                FlowuiConfiguration.class
        })
@PropertySource(
        name = "online.digitilius.llmconnection.flowui",
        value = "classpath:/online/digitilius/llmconnection/flowui/module.properties"
)
public class LlmConnectionFlowuiConfiguration {

    @Bean("dllm_LlmConnectionViewControllers")
    public ViewControllersConfiguration viewControllers(ApplicationContext applicationContext,
                                                        AnnotationScanMetadataReaderFactory metadataReaderFactory) {
        ViewControllersConfiguration viewControllers =
                new ViewControllersConfiguration(applicationContext, metadataReaderFactory);
        viewControllers.setBasePackages(List.of("online.digitilius.llmconnection.flowui.view"));
        return viewControllers;
    }
}
