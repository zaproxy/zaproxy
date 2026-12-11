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
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.sameInstance;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.withSettings;

import java.nio.file.Path;
import net.sf.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.quality.Strictness;
import org.parosproxy.paros.Constant;
import org.parosproxy.paros.control.Control;
import org.parosproxy.paros.extension.ExtensionLoader;
import org.parosproxy.paros.extension.history.ExtensionHistory;
import org.parosproxy.paros.model.Model;
import org.parosproxy.paros.model.Session;
import org.parosproxy.paros.model.SiteMap;
import org.parosproxy.paros.model.SiteNode;
import org.parosproxy.paros.network.HttpMessage;
import org.zaproxy.zap.utils.I18N;

/** Unit test for {@link CoreAPI}. */
class CoreAPIUnitTest {

    // Static as CoreAPI caches the extension statically.
    private static ExtensionHistory extHistory;

    private ApiImplementor networkApi;
    private CoreAPI coreApi;
    private SiteMap siteMap;

    @BeforeAll
    static void setUpAll() {
        // Required by the static initialisation of the extension.
        Constant.messages = mock(I18N.class, withSettings().strictness(Strictness.LENIENT));
        extHistory = mock(ExtensionHistory.class);
    }

    @BeforeEach
    void setUp() {
        Model model = mock(Model.class, withSettings().strictness(Strictness.LENIENT));
        Model.setSingletonForTesting(model);
        Session session = mock(Session.class, withSettings().strictness(Strictness.LENIENT));
        given(model.getSession()).willReturn(session);
        siteMap = mock(SiteMap.class, withSettings().strictness(Strictness.LENIENT));
        given(session.getSiteTree()).willReturn(siteMap);
        ExtensionLoader extensionLoader =
                mock(ExtensionLoader.class, withSettings().strictness(Strictness.LENIENT));
        given(extensionLoader.getExtension(ExtensionHistory.class)).willReturn(extHistory);
        Control.initSingletonForTesting(model, extensionLoader);
        reset(extHistory);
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
        assertThat(coreApi.getApiActions(), hasSize(44));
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
    void shouldDeleteSiteNodeById() throws Exception {
        // Given
        String name = "deleteSiteNodeById";
        JSONObject params = new JSONObject();
        params.put("id", "5");
        SiteNode siteNode = mock(SiteNode.class);
        given(siteMap.getSiteNode(5)).willReturn(siteNode);
        // When
        ApiResponse response = coreApi.handleApiAction(name, params);
        // Then
        verify(extHistory).purge(siteMap, siteNode);
        assertThat(response, is(equalTo(ApiResponseElement.OK)));
    }

    @Test
    void shouldThrowDoesNotExistIfNoSiteNodeWithId() throws Exception {
        // Given
        String name = "deleteSiteNodeById";
        JSONObject params = new JSONObject();
        params.put("id", "5");
        given(siteMap.getSiteNode(anyInt())).willReturn(null);
        // When
        ApiException e =
                assertThrows(ApiException.class, () -> coreApi.handleApiAction(name, params));
        // Then
        assertThat(e.getType(), is(equalTo(ApiException.Type.DOES_NOT_EXIST)));
        verify(extHistory, never()).purge(any(), any());
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "NotANumber", ""})
    void shouldThrowIllegalParameterIfSiteNodeIdNotValid(String id) throws Exception {
        // Given
        String name = "deleteSiteNodeById";
        JSONObject params = new JSONObject();
        params.put("id", id);
        // When
        ApiException e =
                assertThrows(ApiException.class, () -> coreApi.handleApiAction(name, params));
        // Then
        assertThat(e.getType(), is(equalTo(ApiException.Type.ILLEGAL_PARAMETER)));
        verify(extHistory, never()).purge(any(), any());
    }
}
