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
package org.zaproxy.zap.view;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.hamcrest.Matchers.sameInstance;

import java.util.concurrent.atomic.AtomicInteger;
import javax.swing.ImageIcon;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.parosproxy.paros.core.scanner.Alert;

/** Unit test for {@link RiskIconProvider}. */
class RiskIconProviderUnitTest {

    @BeforeEach
    @AfterEach
    void resetProvider() {
        RiskIconProvider.setIconSet(RiskIconSet.DEFAULT);
        RiskIconProvider.clearCache();
    }

    @Test
    void shouldUseDefaultSetInitially() {
        // Given / When
        RiskIconSet set = RiskIconProvider.getIconSet();
        // Then
        assertThat(set, is(RiskIconSet.DEFAULT));
    }

    @Test
    void shouldProvideIconForEachValidRisk() {
        for (int risk = Alert.RISK_INFO; risk <= Alert.RISK_HIGH; risk++) {
            // Given / When
            ImageIcon icon = RiskIconProvider.getIcon(risk);
            // Then
            assertThat("risk " + risk, icon, is(notNullValue()));
            assertThat("risk " + risk, icon.getIconWidth() > 0, is(true));
        }
    }

    @Test
    void shouldProvideDistinctIconPerRisk() {
        // Given / When
        ImageIcon low = RiskIconProvider.getIcon(Alert.RISK_LOW);
        ImageIcon high = RiskIconProvider.getIcon(Alert.RISK_HIGH);
        // Then
        assertThat(low, is(not(sameInstance(high))));
    }

    @Test
    void shouldProvideNullIconForInvalidRisk() {
        // Given
        int belowRange = -1;
        int aboveRange = Alert.RISK_HIGH + 1;
        // When
        ImageIcon below = RiskIconProvider.getIcon(belowRange);
        ImageIcon above = RiskIconProvider.getIcon(aboveRange);
        // Then
        assertThat(below, is(nullValue()));
        assertThat(above, is(nullValue()));
    }

    @Test
    void shouldCacheIcons() {
        // Given
        ImageIcon first = RiskIconProvider.getIcon(Alert.RISK_MEDIUM);
        // When
        ImageIcon second = RiskIconProvider.getIcon(Alert.RISK_MEDIUM);
        // Then
        assertThat(second, is(sameInstance(first)));
    }

    @Test
    void shouldRebuildIconsAfterClearingCache() {
        // Given
        ImageIcon before = RiskIconProvider.getIcon(Alert.RISK_MEDIUM);
        // When
        RiskIconProvider.clearCache();
        ImageIcon after = RiskIconProvider.getIcon(Alert.RISK_MEDIUM);
        // Then
        assertThat(after, is(not(sameInstance(before))));
    }

    @Test
    void shouldTreatNullSetAsDefault() {
        // Given / When
        RiskIconProvider.setIconSet(null);
        // Then
        assertThat(RiskIconProvider.getIconSet(), is(RiskIconSet.DEFAULT));
    }

    @Test
    void shouldNotNotifyListenersOrClearCacheIfSetUnchanged() {
        // Given
        AtomicInteger calls = new AtomicInteger();
        RiskIconProvider.addChangeListener(calls::incrementAndGet);
        ImageIcon before = RiskIconProvider.getIcon(Alert.RISK_INFO);
        // When
        RiskIconProvider.setIconSet(RiskIconSet.DEFAULT);
        // Then
        assertThat(calls.get(), is(0));
        assertThat(RiskIconProvider.getIcon(Alert.RISK_INFO), is(sameInstance(before)));
    }
}
