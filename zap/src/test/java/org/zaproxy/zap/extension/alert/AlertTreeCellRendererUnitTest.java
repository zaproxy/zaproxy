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
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.withSettings;

import org.apache.commons.httpclient.URI;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.parosproxy.paros.Constant;
import org.parosproxy.paros.core.scanner.Alert;
import org.parosproxy.paros.model.HistoryReference;
import org.parosproxy.paros.model.Model;
import org.zaproxy.zap.WithConfigsTest;

/** Unit test for {@link AlertTreeCellRenderer}. */
class AlertTreeCellRendererUnitTest {

    private AlertTreeModel model;

    @BeforeEach
    void setUp() {
        WithConfigsTest.setUpConstantMessages();
        // The renderer scales its icons, which reads the view options.
        Model.setSingletonForTesting(
                mock(Model.class, withSettings().defaultAnswer(RETURNS_DEEP_STUBS)));
        model = new AlertTreeModel(mock(ExtensionAlert.class));
    }

    @Test
    void shouldUseGroupRiskForIconWhenAlertChangedInPlace() throws Exception {
        // Given
        Alert alert = alert(Alert.RISK_LOW, Alert.CONFIDENCE_MEDIUM);
        model.addPath(alert);
        AlertNode group = model.getRoot().getChildAt(0);
        // When - changed without updating the tree
        alert.setRisk(Alert.RISK_HIGH);
        // Then
        assertThat(AlertTreeCellRenderer.getGroupIconUrl(group), is(Constant.LOW_FLAG_IMAGE_URL));
    }

    @Test
    void shouldUseFalsePositiveIconForFalsePositiveGroup() throws Exception {
        // Given
        model.addPath(alert(Alert.RISK_HIGH, Alert.CONFIDENCE_FALSE_POSITIVE));
        // When
        AlertNode group = model.getRoot().getChildAt(0);
        // Then
        assertThat(AlertTreeCellRenderer.getGroupIconUrl(group), is(Constant.OK_FLAG_IMAGE_URL));
    }

    @Test
    void shouldUseRiskIconForEachRisk() throws Exception {
        // Given
        model.addPath(alert(Alert.RISK_INFO, Alert.CONFIDENCE_MEDIUM));
        model.addPath(alert(Alert.RISK_MEDIUM, Alert.CONFIDENCE_MEDIUM));
        // When - groups are sorted by risk, highest first
        AlertNode medium = model.getRoot().getChildAt(0);
        AlertNode info = model.getRoot().getChildAt(1);
        // Then
        assertThat(AlertTreeCellRenderer.getGroupIconUrl(medium), is(Constant.MED_FLAG_IMAGE_URL));
        assertThat(AlertTreeCellRenderer.getGroupIconUrl(info), is(Constant.INFO_FLAG_IMAGE_URL));
    }

    private static Alert alert(int risk, int confidence) throws Exception {
        Alert alert = new Alert(1, risk, confidence, "Alert A");
        alert.setUri("https://www.example.com");
        HistoryReference href = mock(HistoryReference.class);
        given(href.getMethod()).willReturn("GET");
        given(href.getURI()).willReturn(new URI("https://www.example.com", true));
        alert.setHistoryRef(href);
        return alert;
    }
}
