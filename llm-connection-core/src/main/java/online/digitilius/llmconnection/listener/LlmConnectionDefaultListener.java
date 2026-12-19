// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.listener;

import io.jmix.core.UnconstrainedDataManager;
import io.jmix.core.event.EntityChangedEvent;
import online.digitilius.llmconnection.entity.LlmConnection;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import org.springframework.context.event.EventListener;
import org.springframework.lang.Nullable;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Component
public class LlmConnectionDefaultListener {

    private final UnconstrainedDataManager unconstrainedDataManager;

    public LlmConnectionDefaultListener(UnconstrainedDataManager unconstrainedDataManager) {
        this.unconstrainedDataManager = unconstrainedDataManager;
    }

    @EventListener
    @Transactional
    public void onLlmConnectionChanged(EntityChangedEvent<LlmConnection> event) {
        if (event.getType() == EntityChangedEvent.Type.DELETED) {
            return;
        }
        if (event.getType() == EntityChangedEvent.Type.UPDATED
                && !event.getChanges().isChanged("defaultConnection")
                && !event.getChanges().isChanged("purpose")) {
            return;
        }
        LlmConnection current = unconstrainedDataManager.load(LlmConnection.class)
                .id(event.getEntityId().getValue())
                .one();
        if (!Boolean.TRUE.equals(current.getDefaultConnection())) {
            return;
        }
        List<LlmConnection> others = unconstrainedDataManager.load(LlmConnection.class)
                .query("select e from dllm_LlmConnection e where e.id <> :id and e.defaultConnection = true")
                .parameter("id", current.getId())
                .list();
        for (LlmConnection other : others) {
            if (purposesOverlap(current.getPurpose(), other.getPurpose())) {
                other.setDefaultConnection(false);
                unconstrainedDataManager.saveWithoutReload(other);
            }
        }
    }

    static boolean purposesOverlap(@Nullable LlmConnectionPurpose first, @Nullable LlmConnectionPurpose second) {
        LlmConnectionPurpose a = first == null ? LlmConnectionPurpose.BOTH : first;
        LlmConnectionPurpose b = second == null ? LlmConnectionPurpose.BOTH : second;
        return a == LlmConnectionPurpose.BOTH || b == LlmConnectionPurpose.BOTH || a == b;
    }
}
