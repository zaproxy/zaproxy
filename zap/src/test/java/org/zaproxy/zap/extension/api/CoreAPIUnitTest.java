/*
 * Zed Attack Proxy (ZAP) and its related class files.
 *
 * ZAP is an HTTP/HTTPS proxy for assessing web application security.
 *
 * Copyright 2021 The ZAP Development Team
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
package org.zaproxy.zap.extension.api;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.sameInstance;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.withSettings;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import net.sf.json.JSONObject;
import org.apache.commons.httpclient.URI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.quality.Strictness;
import org.parosproxy.paros.Constant;
import org.parosproxy.paros.db.Database;
import org.parosproxy.paros.db.RecordHistory;
import org.parosproxy.paros.db.TableHistory;
import org.parosproxy.paros.model.HistoryReference;
import org.parosproxy.paros.model.Model;
import org.parosproxy.paros.model.Session;
import org.parosproxy.paros.network.HttpMessage;
import org.parosproxy.paros.network.HttpRequestHeader;
import org.zaproxy.zap.utils.I18N;

/** Unit test for {@link CoreAPI}. */
class CoreAPIUnitTest {

    private static final long SESSION_ID = 42L;

    private ApiImplementor networkApi;
    private CoreAPI coreApi;
    private TableHistory tableHistory;

    @BeforeEach
    void setUp() {
        Model model = mock(Model.class, withSettings().strictness(Strictness.LENIENT));
        Model.setSingletonForTesting(model);
        Database database = mock(Database.class, withSettings().strictness(Strictness.LENIENT));
        tableHistory = mock(TableHistory.class, withSettings().strictness(Strictness.LENIENT));
        Session session = mock(Session.class, withSettings().strictness(Strictness.LENIENT));
        given(model.getDb()).willReturn(database);
        given(database.getTableHistory()).willReturn(tableHistory);
        given(model.getSession()).willReturn(session);
        given(session.getSessionId()).willReturn(SESSION_ID);
        Constant.messages = mock(I18N.class, withSettings().strictness(Strictness.LENIENT));
        networkApi = mock(ApiImplementor.class, withSettings().strictness(Strictness.LENIENT));
        given(networkApi.getPrefix()).willReturn("network");
        API.getInstance().registerApiImplementor(networkApi);
        coreApi = new CoreAPI();
    }

    @AfterEach
    void cleanUp() {
        API.getInstance().removeApiImplementor(networkApi);
        Constant.messages = null;
    }

    @Test
    void shouldAddApiElements() {
        assertThat(coreApi.getApiActions(), hasSize(43));
        assertThat(coreApi.getApiViews(), hasSize(41));
        assertThat(coreApi.getApiOthers(), hasSize(13));
    }

    @Test
    void shouldCallNetworkApiWhenGeneratingRootCaCert() throws Exception {
        // Given
        String name = "generateRootCA";
        JSONObject params = new JSONObject();
        given(networkApi.handleApiAction(any(), any())).willReturn(ApiResponseElement.OK);
        // When
        ApiResponse response = coreApi.handleApiAction(name, params);
        // Then
        verify(networkApi).handleApiAction("generateRootCaCert", params);
        assertThat(response, is(equalTo(ApiResponseElement.OK)));
    }

    @Test
    void shouldCallNetworkApiWhenObtainingRootCaCert() throws Exception {
        // Given
        String name = "rootcert";
        JSONObject params = new JSONObject();
        HttpMessage message = new HttpMessage();
        given(networkApi.handleApiOther(any(), any(), any())).willReturn(message);
        // When
        HttpMessage response = coreApi.handleApiOther(message, name, params);
        // Then
        verify(networkApi).handleApiOther(message, "rootCaCert", params);
        assertThat(response, is(sameInstance(message)));
    }

    @Test
    void shouldGetOneLevelChildPath() throws Exception {
        // Given
        String parent = "/tmp/test";
        String child = "file.txt";
        // When
        Path childPath = CoreAPI.getChildPath(parent, child);
        // Then
        assertThat(childPath.toString(), is(equalTo(parent + "/" + child)));
    }

    @Test
    void shouldGetMultiLevelChildPath() throws Exception {
        // Given
        String parent = "/tmp/test";
        String child = "/a/b/ccc/file.txt";
        // When
        Path childPath = CoreAPI.getChildPath(parent, child);
        // Then
        assertThat(childPath.toString(), is(equalTo(parent + child)));
    }

    @Test
    void shouldDetectPathTraversalInChildPath() throws Exception {
        // Given
        String parent = "/tmp/test";
        String child = "../file.txt";
        // When
        ApiException e =
                assertThrows(ApiException.class, () -> CoreAPI.getChildPath(parent, child));
        // then
        assertThat(e.getMessage(), is(equalTo("ILLEGAL_PARAMETER (fileName)")));
    }

    @Test
    void shouldDetectPathTraversalInDeepChildPath() throws Exception {
        // Given
        String parent = "/tmp/test";
        String child = "aa/bb/../../../file.txt";
        // When
        ApiException e =
                assertThrows(ApiException.class, () -> CoreAPI.getChildPath(parent, child));
        // then
        assertThat(e.getMessage(), is(equalTo("ILLEGAL_PARAMETER (fileName)")));
    }

    @Test
    void shouldReturnMessagesFilteredByHistoryType() throws Exception {
        // Given
        given(tableHistory.getHistoryIdsOfHistType(SESSION_ID, HistoryReference.TYPE_PROXIED))
                .willReturn(List.of(10));
        given(tableHistory.read(10)).willReturn(recordHistory(10, HistoryReference.TYPE_PROXIED));
        JSONObject params = new JSONObject();
        params.put("historyType", String.valueOf(HistoryReference.TYPE_PROXIED));
        // When
        ApiResponse response = coreApi.handleApiView("messages", params);
        // Then
        assertThat(response, is(instanceOf(ApiResponseList.class)));
        List<ApiResponse> items = ((ApiResponseList) response).getItems();
        assertThat(items, hasSize(1));
        assertThat(((ApiResponseSet<?>) items.get(0)).getValues().get("id"), is(equalTo("10")));
        assertThat(
                ((ApiResponseSet<?>) items.get(0)).getValues().get("type"),
                is(equalTo(String.valueOf(HistoryReference.TYPE_PROXIED))));
        verify(tableHistory, never()).getHistoryIds(SESSION_ID);
    }

    @Test
    void shouldReturnMessagesFilteredByMultipleHistoryTypes() throws Exception {
        // Given
        given(
                        tableHistory.getHistoryIdsOfHistType(
                                SESSION_ID,
                                HistoryReference.TYPE_PROXIED,
                                HistoryReference.TYPE_SCANNER))
                .willReturn(List.of(10, 11));
        given(tableHistory.read(10)).willReturn(recordHistory(10, HistoryReference.TYPE_PROXIED));
        given(tableHistory.read(11)).willReturn(recordHistory(11, HistoryReference.TYPE_SCANNER));
        JSONObject params = new JSONObject();
        params.put(
                "historyType",
                HistoryReference.TYPE_PROXIED + ", " + HistoryReference.TYPE_SCANNER);
        // When
        ApiResponse response = coreApi.handleApiView("messages", params);
        // Then
        assertThat(((ApiResponseList) response).getItems(), hasSize(2));
    }

    @Test
    void shouldReturnAllMessagesWhenHistoryTypeNotProvided() throws Exception {
        // Given
        given(tableHistory.getHistoryIds(SESSION_ID)).willReturn(List.of(10, 11));
        given(tableHistory.read(10)).willReturn(recordHistory(10, HistoryReference.TYPE_PROXIED));
        given(tableHistory.read(11)).willReturn(recordHistory(11, HistoryReference.TYPE_SCANNER));
        // When
        ApiResponse response = coreApi.handleApiView("messages", new JSONObject());
        // Then
        assertThat(((ApiResponseList) response).getItems(), hasSize(2));
    }

    @Test
    void shouldCountMessagesFilteredByHistoryType() throws Exception {
        // Given
        given(tableHistory.getHistoryIdsOfHistType(SESSION_ID, HistoryReference.TYPE_SCANNER))
                .willReturn(List.of(11, 12));
        given(tableHistory.read(11)).willReturn(recordHistory(11, HistoryReference.TYPE_SCANNER));
        given(tableHistory.read(12)).willReturn(recordHistory(12, HistoryReference.TYPE_SCANNER));
        JSONObject params = new JSONObject();
        params.put("historyType", String.valueOf(HistoryReference.TYPE_SCANNER));
        // When
        ApiResponse response = coreApi.handleApiView("numberOfMessages", params);
        // Then
        assertThat(((ApiResponseElement) response).getValue(), is(equalTo("2")));
    }

    @Test
    void shouldReturnHarMessagesFilteredByHistoryType() throws Exception {
        // Given
        given(tableHistory.getHistoryIdsOfHistType(SESSION_ID, HistoryReference.TYPE_PROXIED))
                .willReturn(List.of(10));
        given(tableHistory.read(10)).willReturn(recordHistory(10, HistoryReference.TYPE_PROXIED));
        JSONObject params = new JSONObject();
        params.put("historyType", String.valueOf(HistoryReference.TYPE_PROXIED));
        // When
        HttpMessage response = coreApi.handleApiOther(new HttpMessage(), "messagesHar", params);
        // Then
        String body = new String(response.getResponseBody().getBytes(), StandardCharsets.UTF_8);
        assertThat(body.contains("https://www.example.com/"), is(equalTo(true)));
        verify(tableHistory, never()).getHistoryIds(SESSION_ID);
    }

    @Test
    void shouldRejectInvalidHistoryType() {
        // Given
        JSONObject params = new JSONObject();
        params.put("historyType", "proxied");
        // When / Then
        ApiException e =
                assertThrows(ApiException.class, () -> coreApi.handleApiView("messages", params));
        assertThat(e.getMessage(), is(equalTo("ILLEGAL_PARAMETER (historyType)")));
    }

    private static RecordHistory recordHistory(int historyId, int historyType) throws Exception {
        RecordHistory recordHistory = new RecordHistory();
        recordHistory.setHistoryId(historyId);
        recordHistory.setHistoryType(historyType);
        HttpMessage message = recordHistory.getHttpMessage();
        message.getRequestHeader().setMethod(HttpRequestHeader.GET);
        message.getRequestHeader().setURI(new URI("https://www.example.com/", true));
        return recordHistory;
    }
}
