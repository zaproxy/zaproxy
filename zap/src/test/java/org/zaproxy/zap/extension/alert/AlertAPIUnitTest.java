/*
 * Zed Attack Proxy (ZAP) and its related class files.
 *
 * ZAP is an HTTP/HTTPS proxy for assessing web application security.
 *
 * Copyright 2024 The ZAP Development Team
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
package org.zaproxy.zap.extension.alert;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.instanceOf;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.withSettings;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Vector;
import java.util.stream.Collectors;
import javax.xml.parsers.DocumentBuilderFactory;
import net.sf.json.JSONObject;
import org.apache.commons.httpclient.URI;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.quality.Strictness;
import org.parosproxy.paros.core.scanner.Alert;
import org.parosproxy.paros.db.Database;
import org.parosproxy.paros.db.DatabaseException;
import org.parosproxy.paros.db.RecordAlert;
import org.parosproxy.paros.db.TableAlert;
import org.parosproxy.paros.model.HistoryReference;
import org.parosproxy.paros.model.Model;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.zaproxy.zap.WithConfigsTest;
import org.zaproxy.zap.db.TableAlertTag;
import org.zaproxy.zap.extension.api.ApiResponse;
import org.zaproxy.zap.extension.api.ApiResponseElement;
import org.zaproxy.zap.extension.api.ApiResponseList;

/** Unit test for {@link AlertAPI}. */
public class AlertAPIUnitTest {

    private int alertIdCount;
    private TableAlert tableAlert;
    private TableAlertTag tableAlertTag;
    private ExtensionAlert extensionAlert;

    private AlertAPI api;

    @BeforeEach
    void setUp() {
        WithConfigsTest.setUpConstantMessages();

        extensionAlert = mock(ExtensionAlert.class);

        Model model = mock(Model.class, withSettings().strictness(Strictness.LENIENT));
        Model.setSingletonForTesting(model);

        Database db = mock(Database.class);
        given(model.getDb()).willReturn(db);
        tableAlert = mock(TableAlert.class);
        given(db.getTableAlert()).willReturn(tableAlert);
        tableAlertTag = mock(TableAlertTag.class);
        given(db.getTableAlertTag()).willReturn(tableAlertTag);
        alertIdCount = 1;

        api = new AlertAPI(extensionAlert);
    }

    @Test
    void shouldHavePrefix() throws Exception {
        // Given / When
        String prefix = api.getPrefix();
        // Then
        assertThat(prefix, is(equalTo("alert")));
    }

    @Test
    void shouldReturnAlertData() throws Exception {
        // Given
        String name = "alert";
        JSONObject params = new JSONObject();
        int alertId = 1;
        params.put("id", alertId);
        RecordAlert recordAlert = mock(RecordAlert.class);
        given(recordAlert.getAlert()).willReturn("name");

        given(recordAlert.getAlertId()).willReturn(alertId);
        given(recordAlert.getPluginId()).willReturn(1234);
        given(recordAlert.getAlert()).willReturn("Alert Name");
        given(recordAlert.getRisk()).willReturn(1);
        given(recordAlert.getConfidence()).willReturn(2);
        given(recordAlert.getDescription()).willReturn("Alert Description");
        given(recordAlert.getUri()).willReturn("uri");
        given(recordAlert.getParam()).willReturn("param");
        given(recordAlert.getAttack()).willReturn("attack");
        given(recordAlert.getOtherInfo()).willReturn("other info");
        given(recordAlert.getSolution()).willReturn("solution");
        given(recordAlert.getReference()).willReturn("reference");
        given(recordAlert.getHistoryId()).willReturn(123);
        given(recordAlert.getSourceHistoryId()).willReturn(1234);
        given(recordAlert.getEvidence()).willReturn("evidence");
        given(recordAlert.getInputVector()).willReturn("input Vector");
        given(recordAlert.getCweId()).willReturn(10);
        given(recordAlert.getWascId()).willReturn(11);
        given(recordAlert.getSourceId()).willReturn(2);
        given(recordAlert.getAlertRef()).willReturn("1234-1");

        // The alert must be built before the stubbing starts, as building it interacts with the
        // recordAlert mock.
        Alert alert = new Alert(recordAlert);
        given(extensionAlert.getAlert(alertId)).willReturn(alert);
        // When
        ApiResponse response = api.handleApiView(name, params);
        // Then
        assertThat(response.getName(), is(equalTo(name)));
        assertThat(response, is(instanceOf(ApiResponseElement.class)));
        assertThat(
                response.toJSON().toString(),
                is(
                        equalTo(
                                "{\"alert\":{\"sourceid\":\"2\",\"other\":\"other info\",\"method\":\"\",\"evidence\":\"evidence\",\"pluginId\":\"1234\",\"cweid\":\"10\",\"confidence\":\"Medium\",\"sourceMessageId\":1234,\"wascid\":\"11\",\"description\":\"Alert Description\",\"messageId\":\"123\",\"inputVector\":\"input Vector\",\"url\":\"uri\",\"tags\":{},\"reference\":\"reference\",\"solution\":\"solution\",\"alert\":\"Alert Name\",\"param\":\"param\",\"attack\":\"attack\",\"name\":\"Alert Name\",\"risk\":\"Low\",\"id\":\"1\",\"alertRef\":\"1234-1\"}}")));
    }

    @Test
    void shouldReturnAlertDataWithTags() throws Exception {
        // Given
        String name = "alert";
        JSONObject params = new JSONObject();
        int alertId = 1;
        params.put("id", alertId);
        RecordAlert recordAlert = mock(RecordAlert.class);
        given(recordAlert.getAlertId()).willReturn(alertId);
        given(recordAlert.getPluginId()).willReturn(1234);
        given(recordAlert.getAlert()).willReturn("Alert Name");
        given(recordAlert.getAlertRef()).willReturn("1234-1");

        Alert alert = new Alert(recordAlert);
        alert.setTags(Map.of("SYSTEMIC", "true"));
        given(extensionAlert.getAlert(alertId)).willReturn(alert);

        // When
        ApiResponse response = api.handleApiView(name, params);

        // Then
        assertThat(response, is(instanceOf(ApiResponseElement.class)));
        assertThat(
                ((JSONObject) response.toJSON()).getJSONObject("alert").get("tags").toString(),
                is(equalTo("{\"SYSTEMIC\":\"true\"}")));
    }

    @Test
    void shouldNotReturnFalsePositiveAlertsByDefault() throws Exception {
        // Given
        String name = "alerts";
        JSONObject params = new JSONObject();
        alertsWithConfidence(Alert.CONFIDENCE_HIGH, Alert.CONFIDENCE_FALSE_POSITIVE);

        // When
        ApiResponse response = api.handleApiView(name, params);
        // Then
        assertThat(response.getName(), is(equalTo(name)));
        assertThat(response, is(instanceOf(ApiResponseList.class)));
        assertThat(
                response.toJSON().toString(),
                is(
                        equalTo(
                                "{\"alerts\":[{\"sourceid\":\"0\",\"other\":\"\",\"method\":\"\",\"evidence\":\"\",\"pluginId\":\"0\",\"cweid\":\"0\",\"confidence\":\"High\",\"sourceMessageId\":0,\"wascid\":\"0\",\"description\":\"\",\"messageId\":\"0\",\"inputVector\":\"\",\"url\":\"\",\"tags\":{},\"reference\":\"\",\"solution\":\"\",\"alert\":\"\",\"param\":\"\",\"attack\":\"\",\"name\":\"\",\"risk\":\"Informational\",\"id\":\"1\",\"alertRef\":\"0\"}]}")));
    }

    @Test
    void shouldReturnFalsePositiveAlertsWhenSpecified() throws Exception {
        // Given
        String name = "alerts";
        JSONObject params = new JSONObject();
        params.put("falsePositive", true);
        alertsWithConfidence(Alert.CONFIDENCE_HIGH, Alert.CONFIDENCE_FALSE_POSITIVE);

        // When
        ApiResponse response = api.handleApiView(name, params);
        // Then
        assertThat(response.getName(), is(equalTo(name)));
        assertThat(response, is(instanceOf(ApiResponseList.class)));
        assertThat(
                response.toJSON().toString(),
                is(
                        equalTo(
                                "{\"alerts\":[{\"sourceid\":\"0\",\"other\":\"\",\"method\":\"\",\"evidence\":\"\",\"pluginId\":\"0\",\"cweid\":\"0\",\"confidence\":\"High\",\"sourceMessageId\":0,\"wascid\":\"0\",\"description\":\"\",\"messageId\":\"0\",\"inputVector\":\"\",\"url\":\"\",\"tags\":{},\"reference\":\"\",\"solution\":\"\",\"alert\":\"\",\"param\":\"\",\"attack\":\"\",\"name\":\"\",\"risk\":\"Informational\",\"id\":\"1\",\"alertRef\":\"0\"},"
                                        + "{\"sourceid\":\"0\",\"other\":\"\",\"method\":\"\",\"evidence\":\"\",\"pluginId\":\"0\",\"cweid\":\"0\",\"confidence\":\"False Positive\",\"sourceMessageId\":0,\"wascid\":\"0\",\"description\":\"\",\"messageId\":\"0\",\"inputVector\":\"\",\"url\":\"\",\"tags\":{},\"reference\":\"\",\"solution\":\"\",\"alert\":\"\",\"param\":\"\",\"attack\":\"\",\"name\":\"\",\"risk\":\"Informational\",\"id\":\"2\",\"alertRef\":\"0\"}]}")));
    }

    @Test
    void shouldCountAlertsByGroupRiskWhenAlertChangedInPlace() throws Exception {
        // Given
        AlertTreeModel model = treeModel();
        Alert alert = treeAlert(1, Alert.RISK_LOW, Alert.CONFIDENCE_MEDIUM);
        model.addPath(alert);
        model.addPath(treeAlert(2, Alert.RISK_LOW, Alert.CONFIDENCE_MEDIUM));
        alert.setRisk(Alert.RISK_HIGH); // Without updating the tree
        // When
        ApiResponse response = api.handleApiView("alertCountsByRisk", new JSONObject());
        // Then
        String json = response.toJSON().toString();
        assertThat(json, containsString("\"Low\":1"));
        assertThat(json, containsString("\"High\":0"));
    }

    @Test
    void shouldCountFalsePositiveGroupsSeparately() throws Exception {
        // Given
        AlertTreeModel model = treeModel();
        model.addPath(treeAlert(1, Alert.RISK_HIGH, Alert.CONFIDENCE_FALSE_POSITIVE));
        // When
        ApiResponse response = api.handleApiView("alertCountsByRisk", new JSONObject());
        // Then
        String json = response.toJSON().toString();
        assertThat(json, containsString("\"False Positive\":1"));
        assertThat(json, containsString("\"High\":0"));
    }

    @Test
    void shouldListAlertsByGroupRiskWhenAlertChangedInPlace() throws Exception {
        // Given
        AlertTreeModel model = treeModel();
        Alert alert = treeAlert(1, Alert.RISK_LOW, Alert.CONFIDENCE_MEDIUM);
        model.addPath(alert);
        model.addPath(treeAlert(2, Alert.RISK_LOW, Alert.CONFIDENCE_MEDIUM));
        alert.setRisk(Alert.RISK_HIGH); // Without updating the tree
        // When
        ApiResponseList response =
                (ApiResponseList) api.handleApiView("alertsByRisk", new JSONObject());
        // Then
        assertThat(riskListSize(response, Alert.RISK_LOW), is(1));
        assertThat(riskListSize(response, Alert.RISK_HIGH), is(0));
    }

    @Test
    void shouldListFalsePositiveGroupSeparately() throws Exception {
        // Given - one false positive group with alerts of different risks
        AlertTreeModel model = treeModel();
        model.addPath(treeAlert(1, Alert.RISK_HIGH, Alert.CONFIDENCE_FALSE_POSITIVE));
        model.addPath(treeAlert(2, Alert.RISK_LOW, Alert.CONFIDENCE_FALSE_POSITIVE));
        // When
        ApiResponseList response =
                (ApiResponseList) api.handleApiView("alertsByRisk", new JSONObject());
        // Then
        assertThat(response.getItems().size(), is(Alert.NUMBER_RISKS + 1));
        ApiResponseList falsePositives =
                (ApiResponseList) response.getItems().get(Alert.NUMBER_RISKS);
        assertThat(falsePositives.getName(), is("FalsePositive"));
        assertThat(falsePositives.getItems().size(), is(1));
        for (int risk = Alert.RISK_INFO; risk <= Alert.RISK_HIGH; risk++) {
            assertThat(riskListSize(response, risk), is(0));
        }
    }

    @Test
    void shouldNotListAlertChangedInPlaceUntilTreeUpdated() throws Exception {
        // Given
        AlertTreeModel model = treeModel();
        Alert alert = treeAlert(1, Alert.RISK_LOW, Alert.CONFIDENCE_MEDIUM);
        model.addPath(alert);
        model.addPath(treeAlert(2, Alert.RISK_LOW, Alert.CONFIDENCE_MEDIUM));
        alert.setConfidence(Alert.CONFIDENCE_FALSE_POSITIVE); // Without updating the tree
        // When
        ApiResponseList response =
                (ApiResponseList) api.handleApiView("alertsByRisk", new JSONObject());
        // Then - only the alert that still belongs to the group is listed
        String lowList = response.getItems().get(Alert.RISK_LOW).toJSON().toString();
        assertThat(lowList, containsString("\"id\":\"2\""));
        assertThat(lowList, not(containsString("\"id\":\"1\"")));
        assertThat(riskListSize(response, Alert.NUMBER_RISKS), is(0));

        // When - the tree is updated
        model.updatePath(alert);
        response = (ApiResponseList) api.handleApiView("alertsByRisk", new JSONObject());
        // Then
        assertThat(riskListSize(response, Alert.RISK_LOW), is(1));
        assertThat(riskListSize(response, Alert.NUMBER_RISKS), is(1));
    }

    @Test
    void shouldConvertAlertsByRiskToXml() throws Exception {
        // Given
        treeModel();
        ApiResponse response = api.handleApiView("alertsByRisk", new JSONObject());
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().newDocument();
        Element root = doc.createElement("alertsByRisk");
        // When
        response.toXML(doc, root);
        // Then
        assertThat(root.getChildNodes().getLength(), is(Alert.NUMBER_RISKS + 1));
        assertThat(root.getLastChild().getNodeName(), is("FalsePositive"));
    }

    private AlertTreeModel treeModel() {
        AlertTreeModel model = new AlertTreeModel(extensionAlert);
        given(extensionAlert.getTreeModel()).willReturn(model);
        return model;
    }

    private static Alert treeAlert(int id, int risk, int confidence) throws Exception {
        String uri = "https://www.example.com/" + id;
        Alert alert = new Alert(1, risk, confidence, "Alert A");
        alert.setAlertId(id);
        alert.setUri(uri);
        HistoryReference href = mock(HistoryReference.class);
        given(href.getMethod()).willReturn("GET");
        given(href.getURI()).willReturn(new URI(uri, true));
        alert.setHistoryRef(href);
        return alert;
    }

    /** Gets the number of alert groups listed under the given risk, or false positives. */
    private static int riskListSize(ApiResponseList response, int risk) {
        return ((ApiResponseList) response.getItems().get(risk)).getItems().size();
    }

    private void alertsWithConfidence(int... confidences) throws DatabaseException {
        List<RecordAlert> alerts = Arrays.stream(confidences).mapToObj(this::recordAlert).toList();
        Vector<Integer> alertIds =
                alerts.stream()
                        .map(RecordAlert::getAlertId)
                        .collect(Collectors.toCollection(Vector::new));
        given(tableAlert.getAlertList()).willReturn(alertIds);
        for (RecordAlert alert : alerts) {
            given(tableAlert.read(alert.getAlertId())).willReturn(alert);
        }
    }

    private RecordAlert recordAlert(int confidence) {
        RecordAlert recordAlert = mock();
        given(recordAlert.getAlertId()).willReturn(alertIdCount++);
        given(recordAlert.getConfidence()).willReturn(confidence);
        return recordAlert;
    }
}
