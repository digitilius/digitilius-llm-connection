package online.digitilius.llmconnection.flowui.view.llmconnection;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.view.DefaultMainViewParent;
import io.jmix.flowui.view.DialogMode;
import io.jmix.flowui.view.LookupComponent;
import io.jmix.flowui.view.StandardListView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import online.digitilius.llmconnection.entity.LlmConnection;

@Route(value = "llm-connections", layout = DefaultMainViewParent.class)
@ViewController(id = "dllm_LlmConnection.list")
@ViewDescriptor(path = "llm-connection-list-view.xml")
@LookupComponent("llmConnectionsDataGrid")
@DialogMode(width = "64em")
public class LlmConnectionListView extends StandardListView<LlmConnection> {
}
