// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection.demo.view.main;

import com.vaadin.flow.router.Route;
import io.jmix.flowui.app.main.StandardMainView;
import io.jmix.flowui.view.ViewController;
import io.jmix.flowui.view.ViewDescriptor;

@Route("")
@ViewController(id = "llmdemo_MainView")
@ViewDescriptor(path = "main-view.xml")
public class MainView extends StandardMainView {
}
