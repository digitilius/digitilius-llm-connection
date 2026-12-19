// Copyright 2026 Stanislav Makarov and contributors
// SPDX-License-Identifier: Apache-2.0

package online.digitilius.llmconnection;

import io.jmix.core.security.SystemAuthenticator;
import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.springframework.test.context.junit.jupiter.SpringExtension;

public class AuthenticatedAsSystem implements BeforeEachCallback, AfterEachCallback {

    @Override
    public void beforeEach(ExtensionContext context) {
        authenticator(context).begin();
    }

    @Override
    public void afterEach(ExtensionContext context) {
        authenticator(context).end();
    }

    private static SystemAuthenticator authenticator(ExtensionContext context) {
        return SpringExtension.getApplicationContext(context).getBean(SystemAuthenticator.class);
    }
}
