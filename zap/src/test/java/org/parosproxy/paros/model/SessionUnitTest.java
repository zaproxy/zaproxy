/*
 * Zed Attack Proxy (ZAP) and its related class files.
 *
 * ZAP is an HTTP/HTTPS proxy for assessing web application security.
 *
 * Copyright 2020 The ZAP Development Team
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
package org.parosproxy.paros.model;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;

import java.io.File;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.apache.commons.httpclient.URI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;
import org.parosproxy.paros.Constant;
import org.parosproxy.paros.control.Control;
import org.parosproxy.paros.core.scanner.NameValuePair;
import org.parosproxy.paros.core.scanner.Variant;
import org.parosproxy.paros.db.Database;
import org.parosproxy.paros.db.RecordContext;
import org.parosproxy.paros.db.RecordHistory;
import org.parosproxy.paros.db.TableAlert;
import org.parosproxy.paros.db.TableContext;
import org.parosproxy.paros.db.TableHistory;
import org.parosproxy.paros.db.TableSessionUrl;
import org.parosproxy.paros.db.TableTag;
import org.parosproxy.paros.network.HttpMessage;
import org.zaproxy.zap.WithConfigsTest;
import org.zaproxy.zap.extension.ascan.VariantFactory;
import org.zaproxy.zap.model.Context;
import org.zaproxy.zap.model.SessionStructure;
import org.zaproxy.zap.model.StandardParameterParser;
import org.zaproxy.zap.utils.I18N;

class SessionUnitTest {

    private Session session;
    private VariantFactory factory;
    private Model model;

    @BeforeEach
    void setUp() throws Exception {
        factory = new VariantFactory();
        model = mock(Model.class);
        given(model.getVariantFactory()).willReturn(factory);
        Control.initSingletonForTesting(model);
        Constant.messages = new I18N(Locale.ENGLISH);

        session = new Session(model);
        given(model.getSession()).willReturn(session);
    }

    /** Tests related to {@link Context}. */
    static class ContextRelatedUnitTest extends WithConfigsTest {

        private Session session;
        private TableContext tableContext;

        @BeforeEach
        void setup() {
            Database database = mock(Database.class);
            given(model.getDb()).willReturn(database);
            tableContext = mock(TableContext.class);
            given(database.getTableContext()).willReturn(tableContext);

            session = new Session(model);
        }

        @Test
        void shouldImportContextWithJustName() throws Exception {
            // Given
            String name = "Context Name";
            File contextFile = contextFile(String.format("<name>%s</name>", name));
            // When
            Context context = session.importContext(contextFile);
            // Then
            assertThat(context.getId(), is(equalTo(1)));
            assertThat(context.getName(), is(equalTo(name)));
            assertThat(context.getDescription(), is(nullValue()));
            assertThat(context.isInScope(), is(equalTo(false)));
            assertThat(context.getIncludeInContextRegexs(), is(empty()));
            assertThat(context.getExcludeFromContextRegexs(), is(empty()));
            assertThat(context.getTechSet(), is(notNullValue()));
            assertThat(context.getTechSet().getIncludeTech(), is(empty()));
            assertThat(context.getTechSet().getExcludeTech(), is(empty()));
            assertThat(context.getUrlParamParser(), is(instanceOf(StandardParameterParser.class)));
            assertThat(context.getPostParamParser(), is(instanceOf(StandardParameterParser.class)));
            assertThat(context.getDataDrivenNodes(), is(empty()));
        }

        private static File contextFile(String content) throws Exception {
            Path file = Files.createTempFile(tempDir, "context", null);
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                writer.write(
                        "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"no\"?>\n"
                                + "<configuration>\n"
                                + "    <context>");
                writer.write(content);
                writer.write("\n" + "    </context>\n" + "</configuration>");
            }
            return file.toFile();
        }
    }

    private static final class LeadNameVariant implements Variant {

        LeadNameVariant() {}

        @Override
        public String getLeafName(String nodeName, HttpMessage msg) {
            return "Test";
        }

        @Override
        public void setMessage(HttpMessage msg) {}

        @Override
        public List<NameValuePair> getParamList() {
            return null;
        }

        @Override
        public String setParameter(
                HttpMessage msg, NameValuePair originalPair, String param, String value) {
            return null;
        }

        @Override
        public String setEscapedParameter(
                HttpMessage msg, NameValuePair originalPair, String param, String value) {
            return null;
        }
    }

    @Test
    void shouldIncludeDataDrivenNodesInScope() {
        // Given
        var context = new Context(session, 1);
        session.addContext(context);
        SiteMap siteMap = SiteMap.createTree(model);
        var hostNode = new SiteNode(siteMap, HistoryReference.TYPE_ZAP_USER, "https://example.com");
        var ddn =
                new SiteNode(
                        siteMap,
                        HistoryReference.TYPE_ZAP_USER,
                        SessionStructure.DATA_DRIVEN_NODE_PREFIX
                                + "id"
                                + SessionStructure.DATA_DRIVEN_NODE_POSTFIX);
        var endNode = new SiteNode(siteMap, HistoryReference.TYPE_ZAP_USER, "endpoint");
        siteMap.getRoot().add(hostNode);
        hostNode.add(ddn);
        ddn.add(endNode);
        context.setIncludeInContextRegexs(List.of("https://example.com/[^/?]+/endpoint"));
        // When / Then
        assertThat(session.isIncludedInScope(endNode), is(true));
        assertThat(session.isInScope(endNode), is(true));
    }

    @Test
    void shouldExcludeDataDrivenNodesFromScope() {
        // Given
        var context = new Context(session, 1);
        session.addContext(context);
        SiteMap siteMap = SiteMap.createTree(model);
        var hostNode = new SiteNode(siteMap, HistoryReference.TYPE_ZAP_USER, "https://example.com");
        var ddn =
                new SiteNode(
                        siteMap,
                        HistoryReference.TYPE_ZAP_USER,
                        SessionStructure.DATA_DRIVEN_NODE_PREFIX
                                + "id"
                                + SessionStructure.DATA_DRIVEN_NODE_POSTFIX);
        var endNode = new SiteNode(siteMap, HistoryReference.TYPE_ZAP_USER, "endpoint");
        siteMap.getRoot().add(hostNode);
        hostNode.add(ddn);
        ddn.add(endNode);
        context.setIncludeInContextRegexs(List.of("https://example.com.*"));
        context.setExcludeFromContextRegexs(List.of("https://example.com/[^/?]+/endpoint"));
        // When / Then
        assertThat(session.isExcludedFromScope(endNode), is(true));
        assertThat(session.isInScope(endNode), is(false));
    }

    @Test
    void shouldGetContextsForDataDrivenNodes() {
        // Given
        var context = new Context(session, 1);
        session.addContext(context);
        SiteMap siteMap = SiteMap.createTree(model);
        var hostNode = new SiteNode(siteMap, HistoryReference.TYPE_ZAP_USER, "https://example.com");
        var ddn =
                new SiteNode(
                        siteMap,
                        HistoryReference.TYPE_ZAP_USER,
                        SessionStructure.DATA_DRIVEN_NODE_PREFIX
                                + "id"
                                + SessionStructure.DATA_DRIVEN_NODE_POSTFIX);
        var endNode = new SiteNode(siteMap, HistoryReference.TYPE_ZAP_USER, "endpoint");
        siteMap.getRoot().add(hostNode);
        hostNode.add(ddn);
        ddn.add(endNode);
        context.setIncludeInContextRegexs(List.of("https://example.com/[^/?]+/endpoint"));
        // When / Then
        assertThat(session.getContextsForNode(endNode), is(List.of(context)));
    }

    /** Tests for opening a session with the low memory option set. */
    @Nested
    class LowMemory {

        private static final long SESSION_ID = 1;

        private TableHistory tableHistory;
        private TableAlert tableAlert;
        private TableContext tableContext;
        private MockedStatic<Constant> constant;

        @BeforeEach
        void setUp() throws Exception {
            Database database = mock(Database.class);
            given(model.getDb()).willReturn(database);
            tableHistory = mock(TableHistory.class);
            given(database.getTableHistory()).willReturn(tableHistory);
            tableAlert = mock(TableAlert.class);
            tableContext = mock(TableContext.class);
            given(database.getTableContext()).willReturn(tableContext);
            given(database.getTableSessionUrl()).willReturn(mock(TableSessionUrl.class));

            HistoryReference.setTableHistory(tableHistory);
            HistoryReference.setTableTag(mock(TableTag.class));
            HistoryReference.setTableAlert(tableAlert);

            constant = mockStatic(Constant.class, CALLS_REAL_METHODS);
            constant.when(Constant::isLowMemoryOptionSet).thenReturn(true);

            session = new Session(model);
        }

        @AfterEach
        void cleanUp() {
            constant.close();
            HistoryReference.setTableHistory(null);
            HistoryReference.setTableTag(null);
            HistoryReference.setTableAlert(null);
        }

        @ParameterizedTest
        @ValueSource(ints = {HistoryReference.TYPE_PROXIED, HistoryReference.TYPE_SPIDER})
        void shouldLoadAlertsWhenOpeningSession(int historyType) throws Exception {
            // Given
            int historyId = 10;
            given(tableHistory.getHistoryIdsOfHistType(eq(SESSION_ID), any(int[].class)))
                    .willAnswer(
                            invocation -> {
                                Object[] args = invocation.getArguments();
                                return Stream.of(args).skip(1).anyMatch(e -> e.equals(historyType))
                                        ? List.of(historyId)
                                        : List.of();
                            });
            RecordHistory recordHistory = mock(RecordHistory.class);
            given(recordHistory.getHistoryId()).willReturn(historyId);
            given(recordHistory.getHistoryType()).willReturn(historyType);
            given(recordHistory.getHttpMessage())
                    .willReturn(new HttpMessage(new URI("http://example.com/", true)));
            given(tableHistory.read(historyId)).willReturn(recordHistory);
            // When
            session.open(String.valueOf(SESSION_ID));
            // Then
            verify(tableAlert).getAlertsBySourceHistoryId(historyId);
            assertThat(session.getSiteTree(), is(nullValue()));
        }

        @Test
        void shouldOpenSessionWithContext() throws Exception {
            // Given
            String name = "Context Name";
            given(tableContext.getAllData())
                    .willReturn(List.of(new RecordContext(1, 1, RecordContext.TYPE_NAME, name)));
            // When
            session.open(String.valueOf(SESSION_ID));
            // Then
            assertThat(session.getContexts(), hasSize(1));
            assertThat(session.getContext(1).getName(), is(equalTo(name)));
        }
    }
}
