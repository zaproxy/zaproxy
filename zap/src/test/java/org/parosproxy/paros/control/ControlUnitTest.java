/*
 * Zed Attack Proxy (ZAP) and its related class files.
 *
 * ZAP is an HTTP/HTTPS proxy for assessing web application security.
 *
 * Copyright 2026 The ZAP Development Team
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.parosproxy.paros.control;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.parosproxy.paros.db.Database;
import org.parosproxy.paros.extension.ExtensionLoader;
import org.parosproxy.paros.model.Model;
import org.parosproxy.paros.model.SessionListener;

/** Unit test for {@link Control}. */
class ControlUnitTest {

    private Database database;
    private ExtensionLoader extensionLoader;

    @BeforeEach
    void setUp() {
        Model model = mock(Model.class);
        database = mock(Database.class);
        given(model.getDb()).willReturn(database);
        extensionLoader = mock(ExtensionLoader.class);
        Control.initSingletonForTesting(model, extensionLoader);
    }

    @Test
    void shouldNotifyExtensionsOfReopenedDatabaseBeforeCallbackOnSnapshot() {
        // Given
        SessionListener callback = mock(SessionListener.class);
        Control.getSingleton().snapshotSession("file", callback);
        // When
        Control.getSingleton().sessionSnapshot(null);
        // Then
        InOrder order = inOrder(extensionLoader, callback);
        order.verify(extensionLoader).databaseOpen(database);
        order.verify(callback).sessionSnapshot(null);
    }

    @Test
    void shouldNotNotifyExtensionsOfDatabaseOnFailedSnapshot() {
        // Given
        Exception exception = new Exception();
        // When
        Control.getSingleton().sessionSnapshot(exception);
        // Then
        verify(extensionLoader, never()).databaseOpen(any());
    }
}
