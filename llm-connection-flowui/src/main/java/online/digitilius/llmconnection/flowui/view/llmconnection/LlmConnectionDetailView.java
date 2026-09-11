package online.digitilius.llmconnection.flowui.view.llmconnection;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.view.DefaultMainViewParent;
import io.jmix.flowui.view.EditedEntityContainer;
import io.jmix.flowui.view.MessageBundle;
import io.jmix.flowui.view.StandardDetailView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.entity.LlmConnection;
import online.digitilius.llmconnection.entity.LlmConnectionPurpose;
import online.digitilius.llmconnection.entity.LlmProvider;
import online.digitilius.llmconnection.service.LlmConnectionResolver;
import online.digitilius.llmconnection.service.LlmConnectionService;
import org.springframework.beans.factory.annotation.Autowired;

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
    @ViewComponent
    private MessageBundle messageBundle;

    @Subscribe
    public void onInitEntity(final InitEntityEvent<LlmConnection> event) {
        LlmConnection connection = event.getEntity();
        connection.setProvider(LlmProvider.OPENAI_COMPATIBLE);
        connection.setPurpose(LlmConnectionPurpose.BOTH);
        connection.setEnabled(true);
        connection.setBaseUrl("https://api.openai.com");
    }

    @Subscribe(id = "testChatButton", subject = "clickListener")
    public void onTestChatButtonClick(final ClickEvent<JmixButton> event) {
        try {
            String reply = llmConnectionService.testChat(resolver.toSnapshot(getEditedEntity()));
            notifications.create(messageBundle.getMessage("notification.testChatOk") + " " + reply)
                    .show();
        } catch (LlmConnectionException exception) {
            notifications.create(exception.getMessage()).show();
        }
    }

    @Subscribe(id = "testEmbedButton", subject = "clickListener")
    public void onTestEmbedButtonClick(final ClickEvent<JmixButton> event) {
        try {
            float[] vector = llmConnectionService.testEmbed(resolver.toSnapshot(getEditedEntity()));
            notifications.create(messageBundle.getMessage("notification.testEmbedOk") + " " + vector.length)
                    .show();
        } catch (LlmConnectionException exception) {
            notifications.create(exception.getMessage()).show();
        }
    }
}
