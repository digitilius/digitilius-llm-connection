// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.flowui.view.llmconnection;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.component.DetachEvent;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.data.renderer.ComponentRenderer;
import com.vaadin.flow.data.renderer.Renderer;
import com.vaadin.flow.data.renderer.TextRenderer;
import com.vaadin.flow.router.Route;
import io.jmix.core.Messages;
import io.jmix.flowui.UiComponents;
import io.jmix.flowui.component.checkbox.JmixCheckbox;
import io.jmix.flowui.component.grid.DataGrid;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.model.CollectionContainer;
import io.jmix.flowui.view.DefaultMainViewParent;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.Supply;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import online.digitilius.llmconnection.entity.LlmConnection;
import online.digitilius.llmconnection.runtime.LlmConnectionSnapshot;
import online.digitilius.llmconnection.runtime.LlmProviderRegistry;
import online.digitilius.llmconnection.service.LlmConnectionResolver;
import online.digitilius.llmconnection.service.LlmConnectionService;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;

@Route(value = "llm-connections", layout = DefaultMainViewParent.class)
@ViewController(id = "dllm_LlmConnection.list")
@ViewDescriptor(path = "llm-connection-list-view.xml")
@LookupComponent("llmConnectionsDataGrid")
@DialogMode(width = "64em")
public class LlmConnectionListView extends StandardListView<LlmConnection> {

    /**
     * Small shared pool for status pings, so opening the list never blocks the UI thread.
     */
    private static final ExecutorService PING_EXECUTOR = Executors.newFixedThreadPool(4, runnable -> {
        Thread thread = new Thread(runnable, "llm-connection-ping");
        thread.setDaemon(true);
        return thread;
    });

    private final Map<UUID, Boolean> live = new ConcurrentHashMap<>();
    private final List<CompletableFuture<?>> pending = new ArrayList<>();
    private final AtomicInteger generation = new AtomicInteger();
    private int previousPollInterval = -1;

    @Autowired
    private UiComponents uiComponents;
    @Autowired
    private Messages messages;
    @Autowired
    private LlmConnectionResolver resolver;
    @Autowired
    private LlmConnectionService llmConnectionService;
    @Autowired
    private LlmProviderRegistry providerRegistry;
    @ViewComponent
    private CollectionContainer<LlmConnection> llmConnectionsDc;
    @ViewComponent
    private DataGrid<LlmConnection> llmConnectionsDataGrid;

    @Subscribe
    public void onReady(final ReadyEvent event) {
        refreshLive();
    }

    @Subscribe(id = "refreshLiveButton", subject = "clickListener")
    public void onRefreshLiveButtonClick(final ClickEvent<JmixButton> event) {
        refreshLive();
    }

    @Subscribe
    public void onDetach(final DetachEvent event) {
        cancelPending();
    }

    @Supply(to = "llmConnectionsDataGrid.provider", subject = "renderer")
    private Renderer<LlmConnection> llmConnectionsDataGridProviderRenderer() {
        return new TextRenderer<>(connection -> {
            String providerId = connection.getProvider();
            if (providerId == null || providerId.isBlank()) {
                return "";
            }
            try {
                String key = providerRegistry.require(providerId).captionKey();
                String caption = messages.getMessage(key);
                return caption.equals(key) ? providerId : caption;
            } catch (RuntimeException exception) {
                return providerId;
            }
        });
    }

    @Supply(to = "llmConnectionsDataGrid.enabled", subject = "renderer")
    private Renderer<LlmConnection> llmConnectionsDataGridEnabledRenderer() {
        return checkboxRenderer(LlmConnection::getEnabled);
    }

    @Supply(to = "llmConnectionsDataGrid.defaultConnection", subject = "renderer")
    private Renderer<LlmConnection> llmConnectionsDataGridDefaultConnectionRenderer() {
        return checkboxRenderer(LlmConnection::getDefaultConnection);
    }

    @Supply(to = "llmConnectionsDataGrid.live", subject = "renderer")
    private Renderer<LlmConnection> llmConnectionsDataGridLiveRenderer() {
        return new ComponentRenderer<>(connection -> {
            Span span = uiComponents.create(Span.class);
            span.getElement().getThemeList().add("badge");
            Boolean up = live.get(connection.getId());
            if (Boolean.TRUE.equals(up)) {
                span.setText(messages.getMessage(
                        "online.digitilius.llmconnection.flowui.view.llmconnection/llmConnectionsDataGrid.live.up"));
                span.getElement().getThemeList().add("success");
            } else if (Boolean.FALSE.equals(up)) {
                span.setText(messages.getMessage(
                        "online.digitilius.llmconnection.flowui.view.llmconnection/llmConnectionsDataGrid.live.down"));
                span.getElement().getThemeList().add("error");
            } else if (connection.getId() != null && checking(connection.getId())) {
                span.setText(messages.getMessage(
                        "online.digitilius.llmconnection.flowui.view.llmconnection/llmConnectionsDataGrid.live.checking"));
                span.getElement().getThemeList().add("contrast");
            } else {
                span.setText(messages.getMessage(
                        "online.digitilius.llmconnection.flowui.view.llmconnection/llmConnectionsDataGrid.live.unknown"));
                span.getElement().getThemeList().add("contrast");
            }
            return span;
        });
    }

    private Renderer<LlmConnection> checkboxRenderer(Function<LlmConnection, Boolean> getter) {
        return new ComponentRenderer<>(connection -> {
            JmixCheckbox checkbox = uiComponents.create(JmixCheckbox.class);
            checkbox.setValue(Boolean.TRUE.equals(getter.apply(connection)));
            checkbox.setReadOnly(true);
            return checkbox;
        });
    }

    private final Set<UUID> inFlight = ConcurrentHashMap.newKeySet();

    private boolean checking(UUID id) {
        return inFlight.contains(id);
    }

    private void refreshLive() {
        cancelPending();
        live.clear();
        inFlight.clear();
        int current = generation.incrementAndGet();
        UI ui = UI.getCurrent();
        for (LlmConnection connection : llmConnectionsDc.getItems()) {
            UUID id = connection.getId();
            if (!Boolean.TRUE.equals(connection.getEnabled())) {
                live.put(id, false);
                continue;
            }
            LlmConnectionSnapshot snapshot;
            try {
                snapshot = resolver.toSnapshot(connection);
            } catch (RuntimeException exception) {
                live.put(id, false);
                continue;
            }
            if (ui == null) {
                continue;
            }
            inFlight.add(id);
            CompletableFuture<Boolean> future = CompletableFuture
                    .supplyAsync(() -> llmConnectionService.ping(snapshot), PING_EXECUTOR)
                    .exceptionally(throwable -> false);
            future.thenAccept(up -> ui.access(() -> {
                if (generation.get() != current) {
                    return;
                }
                inFlight.remove(id);
                live.put(id, up);
                llmConnectionsDataGrid.getDataProvider().refreshItem(connection);
                if (inFlight.isEmpty()) {
                    stopPolling(ui);
                }
            }));
            pending.add(future);
        }
        if (ui != null && !inFlight.isEmpty()) {
            // works without server push as well: the client polls until all pings finish
            previousPollInterval = ui.getPollInterval();
            ui.setPollInterval(1000);
        }
        llmConnectionsDataGrid.getDataProvider().refreshAll();
    }

    private void stopPolling(UI ui) {
        ui.setPollInterval(previousPollInterval);
    }

    private void cancelPending() {
        generation.incrementAndGet();
        pending.forEach(future -> future.cancel(true));
        pending.clear();
        if (!inFlight.isEmpty()) {
            inFlight.clear();
            UI ui = UI.getCurrent();
            if (ui != null) {
                stopPolling(ui);
            }
        }
    }
}
