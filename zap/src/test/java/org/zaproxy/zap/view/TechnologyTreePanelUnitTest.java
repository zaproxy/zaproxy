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
import static org.mockito.Mockito.mock;

import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import javax.swing.JScrollPane;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.parosproxy.paros.Constant;
import org.zaproxy.zap.model.Tech;
import org.zaproxy.zap.model.TechSet;
import org.zaproxy.zap.utils.I18N;

/** Unit test for {@link TechnologyTreePanel}. */
class TechnologyTreePanelUnitTest {

    private TechnologyTreePanel panel;

    @BeforeEach
    void setUp() {
        Constant.messages = mock(I18N.class);
        panel = new TechnologyTreePanel("Technology");
    }

    @Test
    void shouldKeepParentTechIncludedWhenChildTechIsExcluded() {
        // Given
        TechSet techSet = TechSet.getAllTech();
        techSet.exclude(Tech.SPRING);
        // When
        panel.setTechSet(techSet);
        TechSet result = panel.getTechSet();
        // Then
        assertThat(result.includes(Tech.JAVA), is(true));
        assertThat(result.includes(Tech.SPRING), is(false));
    }

    @Test
    void shouldKeepParentTechCheckedWhenUncheckingChildTech() {
        // When
        click(Tech.SPRING);
        TechSet result = panel.getTechSet();
        // Then
        assertThat(result.includes(Tech.JAVA), is(true));
        assertThat(result.includes(Tech.SPRING), is(false));
    }

    @Test
    void shouldExcludeParentAndChildTechWhenUncheckingParentTech() {
        // When
        click(Tech.JAVA);
        TechSet result = panel.getTechSet();
        // Then
        assertThat(result.includes(Tech.JAVA), is(false));
        assertThat(result.includes(Tech.SPRING), is(false));
    }

    @Test
    void shouldCheckParentTechWhenCheckingChildTech() {
        // Given
        click(Tech.JAVA);
        // When
        click(Tech.SPRING);
        TechSet result = panel.getTechSet();
        // Then
        assertThat(result.includes(Tech.JAVA), is(true));
        assertThat(result.includes(Tech.SPRING), is(true));
    }

    @Test
    void shouldUncheckCategoryWhenAllItsTechsAreUnchecked() {
        // When
        click(Tech.Git);
        click(Tech.SVN);
        TechSet result = panel.getTechSet();
        // Then
        assertThat(result.includes(Tech.SCM), is(false));
        assertThat(result.includes(Tech.Git), is(false));
        assertThat(result.includes(Tech.SVN), is(false));
    }

    private void click(Tech tech) {
        JTree tree = (JTree) ((JScrollPane) panel.getComponent(0)).getViewport().getView();
        tree.setSize(tree.getPreferredSize());
        Rectangle bounds = tree.getPathBounds(findPath(tree, tech.getUiName()));
        MouseEvent event =
                new MouseEvent(
                        tree,
                        MouseEvent.MOUSE_CLICKED,
                        0,
                        0,
                        bounds.x + 1,
                        bounds.y + 1,
                        1,
                        false,
                        MouseEvent.BUTTON1);
        tree.dispatchEvent(event);
    }

    private static TreePath findPath(JTree tree, String name) {
        for (int row = 0; row < tree.getRowCount(); row++) {
            TreePath path = tree.getPathForRow(row);
            DefaultMutableTreeNode node = (DefaultMutableTreeNode) path.getLastPathComponent();
            if (name.equals(node.getUserObject())) {
                return path;
            }
        }
        throw new IllegalArgumentException("Tech not found: " + name);
    }
}
