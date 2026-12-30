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

import java.awt.Window;
import java.net.URL;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.ImageIcon;
import javax.swing.SwingUtilities;
import org.parosproxy.paros.core.scanner.Alert;

/**
 * Single entry point for the alert risk icons, delegating to the currently selected {@link
 * RiskIconSet}. Icons are cached until the icon set changes.
 *
 * @since 2.18.0
 */
public final class RiskIconProvider {

    private static final List<Runnable> LISTENERS = new CopyOnWriteArrayList<>();

    private static volatile RiskIconSet iconSet = RiskIconSet.DEFAULT;
    private static final Map<Integer, ImageIcon> cache = new ConcurrentHashMap<>();

    private RiskIconProvider() {}

    /**
     * Gets the icon for the given risk, using the current icon set.
     *
     * @param risk the risk, {@link Alert#RISK_INFO} to {@link Alert#RISK_HIGH}.
     * @return the icon, or {@code null} if the risk is not valid.
     */
    public static ImageIcon getIcon(int risk) {
        URL url = iconSet.getIconUrl(risk);
        if (url == null) {
            return null;
        }
        return cache.computeIfAbsent(risk, r -> new ImageIcon(url));
    }

    public static RiskIconSet getIconSet() {
        return iconSet;
    }

    /**
     * Sets the icon set, clearing the cache and notifying the listeners if it changed.
     *
     * @param newSet the new icon set, {@code null} means the default.
     */
    public static void setIconSet(RiskIconSet newSet) {
        RiskIconSet s = newSet == null ? RiskIconSet.DEFAULT : newSet;
        if (s == iconSet) {
            return;
        }
        iconSet = s;
        clearCache();
        LISTENERS.forEach(Runnable::run);
        SwingUtilities.invokeLater(
                () -> {
                    for (Window w : Window.getWindows()) {
                        w.repaint();
                    }
                });
    }

    /** Clears the cached icons, they are rebuilt on demand. */
    public static void clearCache() {
        cache.clear();
    }

    /** Adds a listener called when the icon set changes, to refresh views holding icons. */
    public static void addChangeListener(Runnable listener) {
        LISTENERS.add(listener);
    }
}
