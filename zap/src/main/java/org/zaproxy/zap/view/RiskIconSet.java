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

import java.net.URL;
import org.parosproxy.paros.Constant;
import org.parosproxy.paros.core.scanner.Alert;

/**
 * The sets of icons available for the alert risks, one icon per risk.
 *
 * <p>To add a set: add a constant here with its icon URLs and a message key {@code
 * view.options.label.riskiconset.<name lowercase>}.
 *
 * @since 2.18.0
 */
public enum RiskIconSet {
    /** The default coloured flags. */
    COLORED_FLAGS(
            Constant.INFO_FLAG_IMAGE_URL,
            Constant.LOW_FLAG_IMAGE_URL,
            Constant.MED_FLAG_IMAGE_URL,
            Constant.HIGH_FLAG_IMAGE_URL,
            Constant.OK_FLAG_IMAGE_URL);

    /** The set used when none (or an unknown one) is configured. */
    public static final RiskIconSet DEFAULT = COLORED_FLAGS;

    private final URL[] urls;
    private final URL falsePositiveUrl;

    RiskIconSet(URL info, URL low, URL medium, URL high, URL falsePositive) {
        falsePositiveUrl = falsePositive;
        // Indexed by risk: Alert.RISK_INFO .. Alert.RISK_HIGH.
        urls = new URL[] {info, low, medium, high};
        assert urls.length == Alert.RISK_HIGH + 1;
    }

    /**
     * Gets the URL of the icon for the given risk.
     *
     * @param risk the risk, {@link Alert#RISK_INFO} to {@link Alert#RISK_HIGH}.
     * @return the URL, or {@code null} if the risk is not valid.
     */
    public URL getIconUrl(int risk) {
        return risk < 0 || risk >= urls.length ? null : urls[risk];
    }

    /**
     * Gets the URL of the icon for false positive alerts, which have no risk.
     *
     * @return the URL, never {@code null}.
     */
    public URL getFalsePositiveIconUrl() {
        return falsePositiveUrl;
    }

    /**
     * Gets the set with the given name, falling back to {@link #DEFAULT}.
     *
     * @param name the name of the set, might be {@code null}.
     * @return the set, never {@code null}.
     */
    public static RiskIconSet fromName(String name) {
        for (RiskIconSet set : values()) {
            if (set.name().equals(name)) {
                return set;
            }
        }
        return DEFAULT;
    }
}
