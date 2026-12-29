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
package org.zaproxy.zap.extension.alert;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.sameInstance;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.withSettings;

import java.util.Locale;
import javax.swing.Icon;
import javax.swing.JTree;
import org.apache.commons.httpclient.URI;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.parosproxy.paros.Constant;
import org.parosproxy.paros.core.scanner.Alert;
import org.parosproxy.paros.model.HistoryReference;
import org.parosproxy.paros.model.Model;
import org.zaproxy.testutils.AbstractGuiTest;
import org.zaproxy.zap.utils.I18N;

/** GUI test for {@link AlertTreeCellRenderer}. */
class AlertTreeCellRendererGuiTest extends AbstractGuiTest {

    private AlertTreeModel model;
    private JTree tree;
    private AlertTreeCellRenderer renderer;

    @BeforeAll
    static void setUpModel() {
        Constant.messages = new I18N(Locale.ENGLISH);
        // The icons are scaled, which reads the view options.
        Model.setSingletonForTesting(
                mock(Model.class, withSettings().defaultAnswer(RETURNS_DEEP_STUBS)));
    }

    @BeforeEach
    void setUp() {
        model = new AlertTreeModel(mock(ExtensionAlert.class));
        // Not using the model, which is changed outside the EDT.
        tree = executeInEdt(() -> new JTree());
        renderer = executeInEdt(AlertTreeCellRenderer::new);
    }

    @Test
    void shouldRenderGroupIconWithGroupRiskWhenAlertChangedInPlace() throws Exception {
        // Given
        Alert changed = alert(1, "Alert A", Alert.RISK_LOW);
        model.addPath(changed);
        model.addPath(alert(2, "Alert B", Alert.RISK_LOW));
        model.addPath(alert(3, "Alert C", Alert.RISK_HIGH));
        AlertNode high = model.getRoot().getChildAt(0);
        AlertNode changedGroup = model.getRoot().getChildAt(1);
        AlertNode low = model.getRoot().getChildAt(2);
        Icon lowIcon = render(low);
        Icon highIcon = render(high);
        // When - changed without updating the tree
        changed.setRisk(Alert.RISK_HIGH);
        Icon icon = render(changedGroup);
        // Then
        assertThat(icon, is(sameInstance(lowIcon)));
        assertThat(icon, is(not(sameInstance(highIcon))));
    }

    @Test
    void shouldRenderFalsePositiveGroupWithItsOwnIcon() throws Exception {
        // Given
        Alert falsePositive = alert(1, "Alert A", Alert.RISK_HIGH);
        falsePositive.setConfidence(Alert.CONFIDENCE_FALSE_POSITIVE);
        model.addPath(falsePositive);
        model.addPath(alert(2, "Alert A", Alert.RISK_HIGH));
        AlertNode high = model.getRoot().getChildAt(0);
        AlertNode falsePositives = model.getRoot().getChildAt(1);
        // When
        Icon icon = render(falsePositives);
        // Then
        assertThat(falsePositives.getRisk(), is(AlertTreeModel.FALSE_POSITIVE_RISK));
        assertThat(icon, is(not(sameInstance(render(high)))));
    }

    private Icon render(AlertNode node) {
        return executeInEdt(
                () -> {
                    renderer.getTreeCellRendererComponent(
                            tree, node, false, false, false, 0, false);
                    return renderer.getIcon();
                });
    }

    private static Alert alert(int id, String name, int risk) throws Exception {
        String uri = "https://www.example.com/" + id;
        Alert alert = new Alert(1, risk, Alert.CONFIDENCE_MEDIUM, name);
        alert.setAlertId(id);
        alert.setUri(uri);
        HistoryReference href = mock(HistoryReference.class);
        given(href.getMethod()).willReturn("GET");
        given(href.getURI()).willReturn(new URI(uri, true));
        alert.setHistoryRef(href);
        return alert;
    }
}
