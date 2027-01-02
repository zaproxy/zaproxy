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
package org.parosproxy.paros.view;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;

import java.awt.Point;
import java.util.prefs.Preferences;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.zaproxy.testutils.AbstractGuiTest;

class AbstractFrameGuiTest extends AbstractGuiTest {

    private static final String PREFIX = "AbstractFrameGuiTest.";
    private static final String POSITION_KEY = PREFIX + "window.position";
    private final Preferences preferences = Preferences.userNodeForPackage(AbstractFrame.class);

    @AfterEach
    void removePreferences() {
        executeInEdt(
                () -> {
                    preferences.remove(POSITION_KEY);
                    preferences.remove(PREFIX + "window.size");
                });
    }

    @ParameterizedTest
    @CsvSource({"0, 25", "25, 0", "25, 35"})
    void shouldRestorePositionOnScreen(int x, int y) {
        assertThat(getFrameLocation(x + "," + y), is(new Point(x, y)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"32767,25", "25,32767", "25,invalid"})
    void shouldCenterFrameWhenSavedPositionIsUnavailable(String position) {
        // Given
        Point defaultLocation = getFrameLocation(null);
        // When / Then
        assertThat(getFrameLocation(position), is(defaultLocation));
    }

    private Point getFrameLocation(String position) {
        return executeInEdt(
                () -> {
                    if (position == null) {
                        preferences.remove(POSITION_KEY);
                    } else {
                        preferences.put(POSITION_KEY, position);
                    }
                    AbstractFrame frame = new AbstractFrame(PREFIX);
                    try {
                        return frame.getLocation();
                    } finally {
                        frame.dispose();
                    }
                });
    }
}
