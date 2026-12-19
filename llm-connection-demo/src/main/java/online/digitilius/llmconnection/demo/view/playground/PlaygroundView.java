// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.demo.view.playground;

import com.vaadin.flow.component.ClickEvent;
import com.vaadin.flow.router.Route;
import io.jmix.flowui.Notifications;
import io.jmix.flowui.component.textarea.JmixTextArea;
import io.jmix.flowui.kit.component.button.JmixButton;
import io.jmix.flowui.view.DefaultMainViewParent;
import io.jmix.flowui.view.StandardView;
import io.jmix.flowui.view.Subscribe;
import io.jmix.flowui.view.ViewComponent;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;
import online.digitilius.llmconnection.LlmConnectionException;
import online.digitilius.llmconnection.service.LlmConnectionResolver;
import online.digitilius.llmconnection.service.LlmConnectionService;
import org.springframework.beans.factory.annotation.Autowired;

@Route(value = "ask", layout = DefaultMainViewParent.class)
@ViewController(id = "llmdemo_PlaygroundView")
@ViewDescriptor(path = "playground-view.xml")
public class PlaygroundView extends StandardView {

    @Autowired
    private LlmConnectionResolver connectionResolver;
    @Autowired
    private LlmConnectionService llmConnectionService;
    @Autowired
    private Notifications notifications;
    @ViewComponent
    private JmixTextArea promptField;
    @ViewComponent
    private JmixTextArea replyField;

    @Subscribe(id = "askButton", subject = "clickListener")
    public void onAskButtonClick(final ClickEvent<JmixButton> event) {
        try {
            String reply = llmConnectionService.chat(connectionResolver.resolveDefault(), promptField.getValue());
            replyField.setValue(reply == null ? "" : reply);
        } catch (LlmConnectionException exception) {
            notifications.create(exception.getMessage()).show();
        }
    }
}
