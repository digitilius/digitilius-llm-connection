// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.flowui.security;

import io.jmix.security.model.EntityAttributePolicyAction;
import io.jmix.security.model.EntityPolicyAction;
import io.jmix.security.role.annotation.EntityAttributePolicy;
import io.jmix.security.role.annotation.EntityPolicy;
import io.jmix.security.role.annotation.ResourceRole;
import io.jmix.securityflowui.role.annotation.MenuPolicy;
import io.jmix.securityflowui.role.annotation.ViewPolicy;
import online.digitilius.llmconnection.entity.LlmConnection;

@ResourceRole(name = "LLM connection manager", code = LlmConnectionManagerRole.CODE)
public interface LlmConnectionManagerRole {

    String CODE = "dllm-llm-connection-manager";

    @EntityPolicy(entityClass = LlmConnection.class, actions = EntityPolicyAction.ALL)
    @EntityAttributePolicy(entityClass = LlmConnection.class, attributes = "*", action = EntityAttributePolicyAction.MODIFY)
    void llmConnection();

    @ViewPolicy(viewIds = {
            "dllm_LlmConnection.list",
            "dllm_LlmConnection.detail"
    })
    @MenuPolicy(menuIds = "dllm_LlmConnection.list")
    void llmConnectionViews();
}
