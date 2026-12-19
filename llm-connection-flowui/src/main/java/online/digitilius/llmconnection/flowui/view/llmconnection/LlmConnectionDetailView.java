// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.flowui.view.llmconnection;

import com.vaadin.flow.component.AbstractField;
import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.router.Route;
import io.jmix.core.Messages;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.component.checkbox.JmixCheckbox;
import io.jmix.flowui.component.combobox.JmixComboBox;
import io.jmix.flowui.component.textfield.JmixPasswordField;
import io.jmix.flowui.component.textfield.TypedTextField;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.view.DefaultMainViewParent;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.entity.LlmConnection;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.entity.LlmProviders;
import online.digitilius.llmconnection.runtime.LlmProviderRegistry;
import online.digitilius.llmconnection.service.LlmConnectionResolver;
import online.digitilius.llmconnection.service.LlmConnectionService;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.ArrayList;
import java.util.List;

@Route(value = "llm-connections/:id", layout = DefaultMainViewParent.class)
@ViewController(id = "dllm_LlmConnection.detail")
@ViewDescriptor(path = "llm-connection-detail-view.xml")
@EditedEntityContainer("llmConnectionDc")
public class LlmConnectionDetailView extends StandardDetailView<LlmConnection> {

    @Autowired
    private LlmConnectionResolver resolver;
    @Autowired
    private LlmConnectionService llmConnectionService;
    @Autowired
    private Notifications notifications;
    @Autowired
    private Messages messages;
    @Autowired
    private LlmProviderRegistry providerRegistry;
    @ViewComponent
    private JmixComboBox<String> providerField;
    @ViewComponent
    private TypedTextField<String> chatModelField;
    @ViewComponent
    private TypedTextField<String> embeddingModelField;
    @ViewComponent
    private JmixPasswordField apiKeyField;
    @ViewComponent
    private JmixCheckbox clearApiKeyField;
    @ViewComponent
    private JmixButton testChatButton;
    @ViewComponent
    private JmixButton testEmbedButton;

    @Subscribe
    public void onInit(final InitEvent event) {
        providerField.setItems(providerRegistry.providerIds());
        providerField.setItemLabelGenerator(this::providerCaption);
    }

    @Subscribe
    public void onReady(final ReadyEvent event) {
        ensureProviderItem(getEditedEntity().getProvider());
        updatePurposeFields();
        updateApiKeyHint();
    }

    @Subscribe
    public void onBeforeSave(final BeforeSaveEvent event) {
        if (Boolean.TRUE.equals(clearApiKeyField.getValue())) {
            LlmConnection connection = getEditedEntity();
            connection.setApiKey(null);
            connection.setEncryptedApiKey(null);
        }
    }

    @Subscribe("clearApiKeyField")
    public void onClearApiKeyFieldComponentValueChange(
            final AbstractField.ComponentValueChangeEvent<?, Boolean> event) {
        boolean clear = Boolean.TRUE.equals(event.getValue());
        if (clear) {
            apiKeyField.clear();
        }
        apiKeyField.setEnabled(!clear);
    }

    @Subscribe("purposeField")
    public void onPurposeFieldComponentValueChange(
            final AbstractField.ComponentValueChangeEvent<?, LlmConnectionPurpose> event) {
        updatePurposeFields();
    }

    @Subscribe
    public void onInitEntity(final InitEntityEvent<LlmConnection> event) {
        LlmConnection connection = event.getEntity();
        connection.setProvider(LlmProviders.OPENAI_COMPATIBLE);
        connection.setPurpose(LlmConnectionPurpose.BOTH);
        connection.setEnabled(true);
        connection.setBaseUrl(providerRegistry.defaultBaseUrl(LlmProviders.OPENAI_COMPATIBLE));
    }

    @Subscribe("providerField")
    public void onProviderFieldComponentValueChange(
            final AbstractField.ComponentValueChangeEvent<?, String> event) {
        if (!event.isFromClient()) {
            return;
        }
        applyProviderBaseUrl(event.getValue());
    }

    @Subscribe(id = "testChatButton", subject = "clickListener")
    public void onTestChatButtonClick(final ClickEvent<JmixButton> event) {
        try {
            String reply = llmConnectionService.testChat(resolver.toSnapshot(getEditedEntity()));
            notifications.create(messages.getMessage(
                            "online.digitilius.llmconnection.flowui.view.llmconnection/notification.testChatOk")
                    + " " + reply)
                    .show();
        } catch (RuntimeException exception) {
            showFailure(exception);
        }
    }

    @Subscribe(id = "testEmbedButton", subject = "clickListener")
    public void onTestEmbedButtonClick(final ClickEvent<JmixButton> event) {
        try {
            float[] vector = llmConnectionService.testEmbed(resolver.toSnapshot(getEditedEntity()));
            notifications.create(messages.getMessage(
                            "online.digitilius.llmconnection.flowui.view.llmconnection/notification.testEmbedOk")
                    + " " + vector.length)
                    .show();
        } catch (RuntimeException exception) {
            showFailure(exception);
        }
    }

    private void showFailure(RuntimeException exception) {
        String message = exception instanceof LlmConnectionException
                ? LlmConnectionService.sanitize(exception.getMessage(), getEditedEntity().getApiKey())
                : LlmConnectionService.describeFailure(exception, getEditedEntity().getApiKey());
        notifications.create(message)
                .withType(Notifications.Type.ERROR)
                .show();
    }

    private void updateApiKeyHint() {
        String stored = getEditedEntity().getEncryptedApiKey();
        boolean hasStored = stored != null && !stored.isBlank();
        apiKeyField.setPlaceholder(hasStored
                ? messages.getMessage("online.digitilius.llmconnection.flowui.view.llmconnection/apiKeyField.storedPlaceholder")
                : "");
        apiKeyField.setHelperText(messages.getMessage(hasStored
                ? "online.digitilius.llmconnection.flowui.view.llmconnection/apiKeyField.storedHelper"
                : "online.digitilius.llmconnection.flowui.view.llmconnection/apiKeyField.helper"));
        clearApiKeyField.setVisible(hasStored);
    }

    private void ensureProviderItem(String providerId) {
        if (providerId == null || providerId.isBlank()) {
            return;
        }
        List<String> ids = new ArrayList<>(providerRegistry.providerIds());
        if (!ids.contains(providerId)) {
            ids.add(providerId);
            providerField.setItems(ids);
        }
    }

    private void applyProviderBaseUrl(String providerId) {
        if (providerId == null || providerId.isBlank()) {
            return;
        }
        String current = getEditedEntity().getBaseUrl();
        if (current == null || current.isBlank() || providerRegistry.isKnownDefaultBaseUrl(current)) {
            try {
                getEditedEntity().setBaseUrl(providerRegistry.defaultBaseUrl(providerId));
            } catch (LlmConnectionException exception) {
                // unknown provider id: keep the current base URL
            }
        }
    }

    private String providerCaption(String providerId) {
        if (providerId == null) {
            return "";
        }
        try {
            String key = providerRegistry.require(providerId).captionKey();
            String caption = messages.getMessage(key);
            return caption.equals(key) ? providerId : caption;
        } catch (LlmConnectionException exception) {
            return providerId;
        }
    }

    private void updatePurposeFields() {
        LlmConnectionPurpose purpose = getEditedEntity().getPurpose();
        boolean chat = purpose != LlmConnectionPurpose.EMBEDDING;
        boolean embed = purpose != LlmConnectionPurpose.CHAT;
        chatModelField.setEnabled(chat);
        embeddingModelField.setEnabled(embed);
        testChatButton.setEnabled(chat);
        testEmbedButton.setEnabled(embed);
    }
}
