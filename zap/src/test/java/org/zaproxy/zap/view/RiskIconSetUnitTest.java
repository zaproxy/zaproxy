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
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;

import java.net.URL;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.parosproxy.paros.core.scanner.Alert;

/** Unit test for {@link RiskIconSet}. */
class RiskIconSetUnitTest {

    @Test
    void shouldDefaultToColoredFlags() {
        // Given / When
        RiskIconSet set = RiskIconSet.DEFAULT;
        // Then
        assertThat(set, is(RiskIconSet.COLORED_FLAGS));
    }

    @Test
    void shouldGetSetByName() {
        // Given
        String name = "COLORED_FLAGS";
        // When
        RiskIconSet set = RiskIconSet.fromName(name);
        // Then
        assertThat(set, is(RiskIconSet.COLORED_FLAGS));
    }

    @Test
    void shouldFallBackToDefaultForUnknownNames() {
        // Given
        String[] names = {null, "", "NOT_A_SET", "colored_flags"};
        for (String name : names) {
            // When
            RiskIconSet set = RiskIconSet.fromName(name);
            // Then
            assertThat("name " + name, set, is(RiskIconSet.DEFAULT));
        }
    }

    @ParameterizedTest
    @EnumSource(RiskIconSet.class)
    void shouldHaveIconUrlForEachRisk(RiskIconSet set) {
        for (int risk = Alert.RISK_INFO; risk <= Alert.RISK_HIGH; risk++) {
            // Given / When
            URL url = set.getIconUrl(risk);
            // Then
            assertThat("risk " + risk, url, is(notNullValue()));
        }
    }

    @ParameterizedTest
    @EnumSource(RiskIconSet.class)
    void shouldHaveFalsePositiveIconUrl(RiskIconSet set) {
        // Given / When
        URL url = set.getFalsePositiveIconUrl();
        // Then
        assertThat(url, is(notNullValue()));
    }

    @ParameterizedTest
    @EnumSource(RiskIconSet.class)
    void shouldNotHaveIconUrlForInvalidRisk(RiskIconSet set) {
        // Given
        int belowRange = -1;
        int aboveRange = Alert.RISK_HIGH + 1;
        // When
        URL below = set.getIconUrl(belowRange);
        URL above = set.getIconUrl(aboveRange);
        // Then
        assertThat(below, is(nullValue()));
        assertThat(above, is(nullValue()));
    }
}
