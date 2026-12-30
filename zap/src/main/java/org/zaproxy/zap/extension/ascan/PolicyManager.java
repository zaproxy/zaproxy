/*
 * Zed Attack Proxy (ZAP) and its related class files.
 *
 * ZAP is an HTTP/HTTPS proxy for assessing web application security.
 *
 * Copyright 2014 The ZAP Development Team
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
package org.zaproxy.zap.extension.ascan;

import java.awt.Window;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.apache.commons.configuration.ConfigurationException;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.parosproxy.paros.Constant;
import org.parosproxy.paros.core.scanner.Plugin.AlertThreshold;
import org.parosproxy.paros.core.scanner.Plugin.AttackStrength;
import org.zaproxy.zap.utils.ZapXmlConfiguration;

public class PolicyManager {

    public static final String POLICY_EXTENSION = ".policy";

    private static final String DEFAULT_POLICY_NAME =
            Constant.messages.getString("ascan.policymgr.default.name");
    public static final String ILLEGAL_POLICY_NAME_CHRS = "/`?*\\<>|\":\t\n\r";

    private List<String> allPolicyNames = null;
    private ExtensionActiveScan extension;

    private static final Logger LOGGER = LogManager.getLogger(PolicyManager.class);

    public PolicyManager(ExtensionActiveScan extension) {
        this.extension = extension;
    }

    public void init() {
        // Force load
        getAllPolicyNames();
    }

    public synchronized List<String> getAllPolicyNames() {
        PluggableScanPolicyManager pluggable = getPluggableManager();
        if (pluggable != null) {
            List<String> names = new ArrayList<>(pluggable.getPolicyNames());
            Collections.sort(names);
            return names;
        }
        if (allPolicyNames == null) {
            allPolicyNames = new ArrayList<>();
            String[] files = Constant.getPoliciesDir().list();
            if (files != null) {
                for (String file : files) {
                    if (file.endsWith(POLICY_EXTENSION)) {
                        LOGGER.debug("Found policy file {}", file);
                        allPolicyNames.add(file.substring(0, file.lastIndexOf(POLICY_EXTENSION)));
                    }
                }
            }
            if (allPolicyNames.isEmpty()) {
                // No policies :( Create a default one
                ScanPolicy defaultPolicy = new ScanPolicy();
                defaultPolicy.setName(DEFAULT_POLICY_NAME);
                // Load from the 'old' configs
                defaultPolicy
                        .getPluginFactory()
                        .loadAllPlugin(extension.getScannerParam().getConfig());
                try {
                    // Note this will add the name to allPolicyNames
                    this.savePolicy(defaultPolicy);
                } catch (ConfigurationException e) {
                    LOGGER.debug(
                            "Failed to create default scan policy in {}",
                            Constant.getPoliciesDir().getAbsolutePath(),
                            e);
                }
            }

            Collections.sort(allPolicyNames);
        }
        return allPolicyNames;
    }

    /**
     * Gets the pluggable manager providing the policies, if any.
     *
     * <p>Only the case when a manager has been registered and it provides at least one policy,
     * otherwise the policies are the ones saved in the policies directory.
     *
     * @return the manager, or {@code null} if the policies are the core ones.
     */
    PluggableScanPolicyManager getPluggableManager() {
        PluggableScanPolicyManager pluggable = extension.getActivePluggableScanPolicyManager();
        if (pluggable == null) {
            return null;
        }
        return pluggable.getPolicyNames().isEmpty() ? null : pluggable;
    }

    /**
     * Creates the editor for the Policy tab of the active scan dialog, provided by the pluggable
     * manager.
     *
     * @param parent the window that will contain the editor.
     * @return the editor, or {@code null} if the core policies are in use or the manager does not
     *     provide an editor.
     */
    ScanPolicyEditor createScanPolicyEditor(Window parent) {
        PluggableScanPolicyManager pluggable = getPluggableManager();
        if (pluggable == null) {
            return null;
        }
        try {
            return pluggable.createScanPolicyEditor(parent);
        } catch (Exception e) {
            LOGGER.warn("Failed to create the scan policy editor, using the core panels:", e);
            return null;
        }
    }

    private ScanPolicy loadPluggablePolicy(PluggableScanPolicyManager pluggable, String name)
            throws ConfigurationException {
        ScanPolicy policy = new ScanPolicy();
        policy.setName(name);
        AlertThreshold threshold = pluggable.getDefaultThreshold(name);
        if (threshold != null && threshold != AlertThreshold.DEFAULT) {
            policy.setDefaultThreshold(threshold);
        }
        AttackStrength strength = pluggable.getDefaultStrength(name);
        if (strength != null && strength != AttackStrength.DEFAULT) {
            policy.setDefaultStrength(strength);
        }
        if (!pluggable.applyPolicy(name, policy.getPluginFactory())) {
            throw new ConfigurationException("Unknown scan policy: " + name);
        }
        policy.updateConfiguration();
        return policy;
    }

    /**
     * Gets the policy with the preferred name, or the manager's default policy, or the first one
     * provided.
     */
    private ScanPolicy getPluggableScanPolicy(
            PluggableScanPolicyManager pluggable, String preferredName)
            throws ConfigurationException {
        return loadPluggablePolicy(pluggable, getPluggablePolicyName(pluggable, preferredName));
    }

    /**
     * Gets the preferred name, or the manager's default policy name, or the name of the first
     * policy provided, whichever is provided by the manager first.
     */
    private static String getPluggablePolicyName(
            PluggableScanPolicyManager pluggable, String preferredName) {
        List<String> names = pluggable.getPolicyNames();
        if (preferredName != null && names.contains(preferredName)) {
            return preferredName;
        }
        String defaultName = pluggable.getDefaultPolicyName();
        if (defaultName != null && names.contains(defaultName)) {
            return defaultName;
        }
        return names.get(0);
    }

    /**
     * Gets the name of the policy that is used by default for active scans.
     *
     * <p>With a pluggable manager this is the configured default policy, if provided by the
     * manager, otherwise the manager's default policy or the first one provided. Without a
     * pluggable manager this is the configured default policy.
     *
     * @return the name of the default policy, might be {@code null}.
     * @see #getDefaultScanPolicy()
     */
    String getDefaultPolicyName() {
        String configuredName = extension.getScannerParam().getDefaultPolicy();
        PluggableScanPolicyManager pluggable = getPluggableManager();
        if (pluggable == null) {
            return configuredName;
        }
        return getPluggablePolicyName(pluggable, configuredName);
    }

    public void savePolicy(ScanPolicy policy) throws ConfigurationException {
        this.savePolicy(policy, null);
    }

    public void savePolicy(ScanPolicy policy, String previousName) throws ConfigurationException {
        if (getPluggableManager() != null) {
            throw new UnsupportedOperationException(
                    "The scan policies can not be saved, they are managed elsewhere.");
        }
        LOGGER.debug("Save policy {}", policy.getName());

        File file = new File(Constant.getPoliciesDir(), policy.getName() + POLICY_EXTENSION);

        ZapXmlConfiguration conf = new ZapXmlConfiguration();
        policy.saveTo(conf);

        if (previousName != null && !previousName.equals(policy.getName())) {
            File oldFile = new File(Constant.getPoliciesDir(), previousName + POLICY_EXTENSION);
            if (oldFile.exists()) {
                oldFile.delete();
            }
        }

        conf.save(file);

        if (previousName != null && previousName.length() > 0) {
            allPolicyNames.remove(previousName);
        }
        if (!allPolicyNames.contains(policy.getName())) {
            allPolicyNames.add(policy.getName());
            Collections.sort(allPolicyNames);
        }
    }

    /**
     * Tells whether or not a scan policy with the given {@code name} exists.
     *
     * <p>Only takes into account the policies saved in the policies directory, use {@link
     * #hasPolicy(String)} to also take into account the policies provided by a pluggable manager.
     *
     * @param name the name of the scan policy
     * @return {@code true} if the scan policy exists, {@code false} otherwise
     * @since 2.4.3
     * @see #hasPolicy(String)
     */
    public static boolean policyExists(String name) {
        return (new File(Constant.getPoliciesDir(), name + POLICY_EXTENSION)).exists();
    }

    /**
     * Tells whether or not a scan policy with the given {@code name} exists, taking into account
     * the policies provided by the pluggable manager, if any.
     *
     * @param name the name of the scan policy
     * @return {@code true} if the scan policy exists, {@code false} otherwise
     */
    boolean hasPolicy(String name) {
        PluggableScanPolicyManager pluggable = getPluggableManager();
        if (pluggable != null) {
            return pluggable.getPolicyNames().contains(name);
        }
        return policyExists(name);
    }

    public ScanPolicy getPolicy(String name) throws ConfigurationException {
        PluggableScanPolicyManager pluggable = getPluggableManager();
        if (pluggable != null) {
            return loadPluggablePolicy(pluggable, name);
        }
        return this.loadPolicy(new File(Constant.getPoliciesDir(), name + POLICY_EXTENSION));
    }

    public ScanPolicy loadPolicy(String name) throws ConfigurationException {
        PluggableScanPolicyManager pluggable = getPluggableManager();
        if (pluggable != null) {
            return loadPluggablePolicy(pluggable, name);
        }
        return this.loadPolicy(new File(Constant.getPoliciesDir(), name + POLICY_EXTENSION));
    }

    private ScanPolicy loadPolicy(File file) throws ConfigurationException {
        File policyFile;
        try {
            // Obtain the name of the file in correct case, for DEFAULT_POLICY_NAME it might not be
            // exactly the same if the file
            // system is case insensitive, thus not matching with the name read directly from the
            // file system (method
            // getAllPolicyNames()).
            policyFile = file.toPath().toRealPath().toFile();
        } catch (IOException e) {
            throw new ConfigurationException(
                    "Failed to obtain the real path of the policy file:", e);
        }
        ScanPolicy policy = new ScanPolicy(new ZapXmlConfiguration(policyFile));
        if (!policyFile.getName().equals(policy.getName() + POLICY_EXTENSION)) {
            // The file name takes precedence in case theres another policy with the same name
            policy.setName(
                    policyFile
                            .getName()
                            .substring(0, policyFile.getName().indexOf(POLICY_EXTENSION)));
        }

        return policy;
    }

    public void importPolicy(File file) throws ConfigurationException, IOException {
        if (getPluggableManager() != null) {
            throw new UnsupportedOperationException(
                    "The scan policies can not be imported, they are managed elsewhere.");
        }
        LOGGER.debug("Import policy from {}", file.getAbsolutePath());
        ScanPolicy policy = new ScanPolicy(new ZapXmlConfiguration(file));
        String baseName = file.getName();
        if (baseName.endsWith(POLICY_EXTENSION)) {
            // Strip off the extension for the 'friendly name' and if we need to prevent overwriting
            // an existing one
            baseName = baseName.substring(0, baseName.indexOf(POLICY_EXTENSION));
        }
        String finalName = baseName;
        File newFile = new File(Constant.getPoliciesDir(), finalName + POLICY_EXTENSION);
        int i = 2;
        while (newFile.exists()) {
            finalName = baseName + i;
            newFile = new File(Constant.getPoliciesDir(), finalName + POLICY_EXTENSION);
            i++;
        }
        policy.setName(finalName);
        this.savePolicy(policy);
    }

    public void exportPolicy(ScanPolicy policy, File file) throws ConfigurationException {
        LOGGER.debug("Export policy to {}", file.getAbsolutePath());
        ZapXmlConfiguration conf = new ZapXmlConfiguration();
        conf.setProperty("policy", policy.getName());
        conf.setProperty("scanner.level", policy.getDefaultThreshold().name());
        conf.setProperty("scanner.strength", policy.getDefaultStrength().name());
        policy.getPluginFactory().saveTo(conf);
        conf.save(file);
    }

    public ScanPolicy getTemplatePolicy() throws ConfigurationException {
        return new ScanPolicy();
    }

    public void deletePolicy(String name) {
        if (getPluggableManager() != null) {
            throw new UnsupportedOperationException(
                    "The scan policies can not be deleted, they are managed elsewhere.");
        }
        LOGGER.debug("Delete policy {}", name);
        File file = new File(Constant.getPoliciesDir(), name + POLICY_EXTENSION);
        if (file.exists()) {
            file.delete();
        }
        this.allPolicyNames.remove(name);
    }

    public ScanPolicy getDefaultScanPolicy() {
        try {
            PluggableScanPolicyManager pluggable = getPluggableManager();
            if (pluggable != null) {
                return getPluggableScanPolicy(
                        pluggable, extension.getScannerParam().getDefaultPolicy());
            }
            String policyName = extension.getScannerParam().getDefaultPolicy();
            if (hasPolicy(policyName)) {
                LOGGER.debug("getDefaultScanPolicy: {}", policyName);
                return this.loadPolicy(policyName);
            }
            // No good, try the default name
            policyName = DEFAULT_POLICY_NAME;
            if (hasPolicy(policyName)) {
                LOGGER.debug("getDefaultScanPolicy (default name): {}", policyName);
                return this.loadPolicy(policyName);
            }
            if (this.allPolicyNames.size() > 0) {
                // Still no joy, try the first
                LOGGER.debug("getDefaultScanPolicy (first one): {}", policyName);
                return this.loadPolicy(this.allPolicyNames.get(0));
            }

        } catch (ConfigurationException e) {
            LOGGER.error(e.getMessage(), e);
        }
        // Return a new 'blank' one
        LOGGER.debug("getDefaultScanPolicy (new blank)");
        return new ScanPolicy();
    }

    public ScanPolicy getAttackScanPolicy() {
        try {
            PluggableScanPolicyManager pluggable = getPluggableManager();
            if (pluggable != null) {
                return getPluggableScanPolicy(
                        pluggable, extension.getScannerParam().getAttackPolicy());
            }
            String policyName = extension.getScannerParam().getAttackPolicy();
            if (hasPolicy(policyName)) {
                return this.loadPolicy(policyName);
            }
            // No good, try the default name
            policyName = DEFAULT_POLICY_NAME;
            if (hasPolicy(policyName)) {
                return this.loadPolicy(policyName);
            }
            if (this.allPolicyNames.size() > 0) {
                // Still no joy, try the first
                return this.loadPolicy(this.allPolicyNames.get(0));
            }
        } catch (ConfigurationException e) {
            LOGGER.error(e.getMessage(), e);
        }
        // Return a new 'blank' one
        return new ScanPolicy();
    }

    public boolean isLegalPolicyName(String str) {
        for (int i = 0; i < str.length(); i++) {
            if (ILLEGAL_POLICY_NAME_CHRS.indexOf(str.charAt(i)) >= 0) {
                return false;
            }
        }
        return true;
    }
}
