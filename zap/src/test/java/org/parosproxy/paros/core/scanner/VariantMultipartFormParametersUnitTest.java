/*
 * Zed Attack Proxy (ZAP) and its related class files.
 *
 * ZAP is an HTTP/HTTPS proxy for assessing web application security.
 *
 * Copyright 2017 The ZAP Development Team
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
package org.parosproxy.paros.core.scanner;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.parosproxy.paros.network.HttpHeader;
import org.parosproxy.paros.network.HttpMalformedHeaderException;
import org.parosproxy.paros.network.HttpMessage;
import org.parosproxy.paros.network.HttpRequestHeader;
import org.zaproxy.zap.core.scanner.InputVector;
import org.zaproxy.zap.core.scanner.InputVector.PayloadFormat;
import org.zaproxy.zap.core.scanner.InputVectorBuilder;

/** Unit test for {@link VariantMultipartFormParameters}. */
class VariantMultipartFormParametersUnitTest {

    private static final String CRLF = "\r\n";
    private static final String DEFAULT_PARAM_CONTENT = "anonymous" + CRLF + "anonymous2";
    private static final String DEFAULT_FILE_NAME = "file.ext";
    private static final String DEFAULT_CONTENT_TYPE = "text/plain";
    private static final String DEFAULT_FILE_PARAM_CONTENT = "contents of the file";

    @Test
    void shouldHaveParametersListEmptyByDefault() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        // When
        List<NameValuePair> parameters = variant.getParamList();
        // Then
        assertThat(parameters, is(empty()));
    }

    @Test
    void shouldNotAllowToModifyReturnedParametersList() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        NameValuePair param =
                new NameValuePair(NameValuePair.TYPE_MULTIPART_DATA_PARAM, "name", "fred", 1);
        // When / Then
        assertThrows(UnsupportedOperationException.class, () -> variant.getParamList().add(param));
    }

    @Test
    void shouldFailToExtractParametersFromUndefinedMessage() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage undefinedMessage = null;
        // Then = IllegalArgumentException
        // When / Then
        assertThrows(IllegalArgumentException.class, () -> variant.setMessage(undefinedMessage));
    }

    @Test
    void shouldExtractParametersFromAllParts() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        // When
        variant.setMessage(createMessage());
        // Then
        assertThat(variant.getParamList().size(), is(equalTo(4)));
        assertThat(variant.getParamList().get(0).getPosition(), is(equalTo(1)));
        assertThat(variant.getParamList().get(0).getName(), is(equalTo("person")));
        assertThat(variant.getParamList().get(0).getValue(), is(equalTo(DEFAULT_PARAM_CONTENT)));
        assertThat(
                variant.getParamList().get(0).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_PARAM)));
        assertThat(variant.getParamList().get(1).getPosition(), is(equalTo(2)));
        assertThat(variant.getParamList().get(1).getName(), is(equalTo("somefile")));
        assertThat(variant.getParamList().get(1).getValue(), is(equalTo(DEFAULT_FILE_NAME)));
        assertThat(
                variant.getParamList().get(1).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_NAME)));
        assertThat(variant.getParamList().get(2).getPosition(), is(equalTo(3)));
        assertThat(variant.getParamList().get(2).getName(), is(equalTo("somefile")));
        assertThat(variant.getParamList().get(2).getValue(), is(equalTo(DEFAULT_CONTENT_TYPE)));
        assertThat(
                variant.getParamList().get(2).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_CONTENTTYPE)));
        assertThat(variant.getParamList().get(3).getPosition(), is(equalTo(4)));
        assertThat(variant.getParamList().get(3).getName(), is(equalTo("somefile")));
        assertThat(
                variant.getParamList().get(3).getValue(), is(equalTo(DEFAULT_FILE_PARAM_CONTENT)));
        assertThat(
                variant.getParamList().get(3).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_PARAM)));
    }

    @Test
    void shouldExtractParametersFromAllPartsHandlingLocaleProperly() {
        Locale defaultLocale = Locale.getDefault();
        try {
            // Given
            VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
            Locale.setDefault(new Locale.Builder().setLanguageTag("tr").build());
            HttpMessage msg = createMessage();
            msg.getRequestHeader()
                    .setHeader(
                            HttpHeader.CONTENT_TYPE,
                            "MULTIPART/FORM-DATA; --------------------------d74496d66958873e");
            // When
            variant.setMessage(msg);
            // Then
            assertThat(variant.getParamList().size(), is(equalTo(4)));
            assertThat(variant.getParamList().get(0).getPosition(), is(equalTo(1)));
            assertThat(variant.getParamList().get(0).getName(), is(equalTo("person")));
            assertThat(
                    variant.getParamList().get(0).getValue(), is(equalTo(DEFAULT_PARAM_CONTENT)));
            assertThat(
                    variant.getParamList().get(0).getType(),
                    is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_PARAM)));
            assertThat(variant.getParamList().get(1).getPosition(), is(equalTo(2)));
            assertThat(variant.getParamList().get(1).getName(), is(equalTo("somefile")));
            assertThat(variant.getParamList().get(1).getValue(), is(equalTo(DEFAULT_FILE_NAME)));
            assertThat(
                    variant.getParamList().get(1).getType(),
                    is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_NAME)));
            assertThat(variant.getParamList().get(2).getPosition(), is(equalTo(3)));
            assertThat(variant.getParamList().get(2).getName(), is(equalTo("somefile")));
            assertThat(variant.getParamList().get(2).getValue(), is(equalTo(DEFAULT_CONTENT_TYPE)));
            assertThat(
                    variant.getParamList().get(2).getType(),
                    is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_CONTENTTYPE)));
            assertThat(variant.getParamList().get(3).getPosition(), is(equalTo(4)));
            assertThat(variant.getParamList().get(3).getName(), is(equalTo("somefile")));
            assertThat(
                    variant.getParamList().get(3).getValue(),
                    is(equalTo(DEFAULT_FILE_PARAM_CONTENT)));
            assertThat(
                    variant.getParamList().get(3).getType(),
                    is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_PARAM)));
        } finally {
            Locale.setDefault(defaultLocale);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"multipart/form-data", "multipart/form-data;", "multipart/form-data; "})
    void shouldExtractParametersFromAllPartsEvenIfContentTypeDoesNotDefineBoundary(
            String contentType) {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        // When
        HttpMessage msg = createMessage();
        msg.getRequestHeader().setHeader(HttpHeader.CONTENT_TYPE, contentType);
        variant.setMessage(msg);
        // Then
        assertThat(variant.getParamList().size(), is(equalTo(4)));
        assertThat(variant.getParamList().get(0).getPosition(), is(equalTo(1)));
        assertThat(variant.getParamList().get(0).getName(), is(equalTo("person")));
        assertThat(variant.getParamList().get(0).getValue(), is(equalTo(DEFAULT_PARAM_CONTENT)));
        assertThat(
                variant.getParamList().get(0).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_PARAM)));
        assertThat(variant.getParamList().get(1).getPosition(), is(equalTo(2)));
        assertThat(variant.getParamList().get(1).getName(), is(equalTo("somefile")));
        assertThat(variant.getParamList().get(1).getValue(), is(equalTo(DEFAULT_FILE_NAME)));
        assertThat(
                variant.getParamList().get(1).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_NAME)));
        assertThat(variant.getParamList().get(2).getPosition(), is(equalTo(3)));
        assertThat(variant.getParamList().get(2).getName(), is(equalTo("somefile")));
        assertThat(variant.getParamList().get(2).getValue(), is(equalTo(DEFAULT_CONTENT_TYPE)));
        assertThat(
                variant.getParamList().get(2).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_CONTENTTYPE)));
        assertThat(variant.getParamList().get(3).getPosition(), is(equalTo(4)));
        assertThat(variant.getParamList().get(3).getName(), is(equalTo("somefile")));
        assertThat(
                variant.getParamList().get(3).getValue(), is(equalTo(DEFAULT_FILE_PARAM_CONTENT)));
        assertThat(
                variant.getParamList().get(3).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_PARAM)));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "foo",
                "--foo",
                "--foo" + HttpHeader.CRLF,
                "--",
                "--" + HttpHeader.CRLF,
                "------",
                "------" + HttpHeader.CRLF,
                "----------",
                "----------" + HttpHeader.CRLF
            })
    void shouldNotExtractParametersIfBoundaryNotIdentified(String body) {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        // When
        HttpMessage msg = createMessage();
        msg.getRequestHeader().setHeader(HttpHeader.CONTENT_TYPE, "multipart/form-data");
        msg.setRequestBody(body);
        variant.setMessage(msg);
        // Then
        assertThat(variant.getParamList().size(), is(equalTo(0)));
    }

    @Test
    void shouldExtractParametersFromAllPartsEventIfTheyContainRegexChars() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createBaseMessage();
        StringBuilder bodySb = new StringBuilder(320);
        bodySb.append("--------------------------d74496d66958873e").append(CRLF);
        bodySb.append("Content-Disposition: form-data; name=\"param[]\"").append(CRLF);
        bodySb.append(CRLF);
        bodySb.append("paramContent[]").append(CRLF);
        bodySb.append("--------------------------d74496d66958873e").append(CRLF);
        bodySb.append("Content-Disposition: form-data; name=\"somefile[]\"; filename=\"file[]\"")
                .append(CRLF);
        bodySb.append("Content-Type: ContentType[]").append(CRLF);
        bodySb.append(CRLF);
        bodySb.append("filecontent[]").append(CRLF);
        bodySb.append("--------------------------d74496d66958873e--").append(CRLF);
        message.setRequestBody(bodySb.toString());
        // When
        variant.setMessage(message);
        // Then
        assertThat(variant.getParamList().size(), is(equalTo(4)));
        assertThat(variant.getParamList().get(0).getPosition(), is(equalTo(1)));
        assertThat(variant.getParamList().get(0).getName(), is(equalTo("param[]")));
        assertThat(variant.getParamList().get(0).getValue(), is(equalTo("paramContent[]")));
        assertThat(
                variant.getParamList().get(0).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_PARAM)));
        assertThat(variant.getParamList().get(1).getPosition(), is(equalTo(2)));
        assertThat(variant.getParamList().get(1).getName(), is(equalTo("somefile[]")));
        assertThat(variant.getParamList().get(1).getValue(), is(equalTo("file[]")));
        assertThat(
                variant.getParamList().get(1).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_NAME)));
        assertThat(variant.getParamList().get(2).getPosition(), is(equalTo(3)));
        assertThat(variant.getParamList().get(2).getName(), is(equalTo("somefile[]")));
        assertThat(variant.getParamList().get(2).getValue(), is(equalTo("ContentType[]")));
        assertThat(
                variant.getParamList().get(2).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_CONTENTTYPE)));
        assertThat(variant.getParamList().get(3).getPosition(), is(equalTo(4)));
        assertThat(variant.getParamList().get(3).getName(), is(equalTo("somefile[]")));
        assertThat(variant.getParamList().get(3).getValue(), is(equalTo("filecontent[]")));
        assertThat(
                variant.getParamList().get(3).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_PARAM)));
    }

    @Test
    void shouldExtractParametersFromAllPartsEvenIfSomeAreEmpty() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createBaseMessage();
        StringBuilder bodySb = new StringBuilder();
        bodySb.append("--------------------------d74496d66958873e").append(CRLF);
        bodySb.append("Content-Disposition: form-data; name=\"param\"").append(CRLF);
        bodySb.append("--------------------------d74496d66958873e").append(CRLF);
        bodySb.append("Content-Disposition: form-data; name=\"somefile\"; filename=\"file\"")
                .append(CRLF);
        bodySb.append("Content-Type: ContentType").append(CRLF);
        bodySb.append(CRLF);
        bodySb.append("filecontent").append(CRLF);
        bodySb.append("--------------------------d74496d66958873e--").append(CRLF);
        message.setRequestBody(bodySb.toString());
        // When
        variant.setMessage(message);
        // Then
        assertThat(variant.getParamList().get(0).getPosition(), is(equalTo(1)));
        assertThat(variant.getParamList().get(0).getName(), is(equalTo("somefile")));
        assertThat(variant.getParamList().get(0).getValue(), is(equalTo("file")));
        assertThat(
                variant.getParamList().get(0).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_NAME)));
        assertThat(variant.getParamList().get(1).getPosition(), is(equalTo(2)));
        assertThat(variant.getParamList().get(1).getName(), is(equalTo("somefile")));
        assertThat(variant.getParamList().get(1).getValue(), is(equalTo("ContentType")));
        assertThat(
                variant.getParamList().get(1).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_CONTENTTYPE)));
        assertThat(variant.getParamList().get(2).getPosition(), is(equalTo(3)));
        assertThat(variant.getParamList().get(2).getName(), is(equalTo("somefile")));
        assertThat(variant.getParamList().get(2).getValue(), is(equalTo("filecontent")));
        assertThat(
                variant.getParamList().get(2).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_FILE_PARAM)));
    }

    @Test
    void shouldExtractParametersWhenBoundyHasMixedCapitalization()
            throws HttpMalformedHeaderException {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpRequestHeader reqHdr =
                new HttpRequestHeader(
                        """
                        POST https://127.0.0.1:8000/login HTTP/1.1
                        host: 127.0.0.1:8000
                        User-Agent: curl/8.7.1
                        Accept: */*
                        Content-Length: 282
                        Content-Type: multipart/form-data; boundary=------------------------o4XsAqQ54LPupcrI0dfahp
                        """);
        String body =
                """
                --------------------------o4XsAqQ54LPupcrI0dfahp\r
                Content-Disposition: form-data; name="email"\r
                \r
                test@example.com\r
                --------------------------o4XsAqQ54LPupcrI0dfahp\r
                Content-Disposition: form-data; name="password"\r
                \r
                testpass123\r
                --------------------------o4XsAqQ54LPupcrI0dfahp--\r
                \r
                """;
        HttpMessage message = new HttpMessage(reqHdr);
        message.setRequestBody(body);
        // When
        variant.setMessage(message);
        // Then
        assertThat(variant.getParamList().get(0).getPosition(), is(equalTo(1)));
        assertThat(variant.getParamList().get(0).getName(), is(equalTo("email")));
        assertThat(variant.getParamList().get(0).getValue(), is(equalTo("test@example.com")));
        assertThat(
                variant.getParamList().get(0).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_PARAM)));
        assertThat(variant.getParamList().get(1).getPosition(), is(equalTo(2)));
        assertThat(variant.getParamList().get(1).getName(), is(equalTo("password")));
        assertThat(variant.getParamList().get(1).getValue(), is(equalTo("testpass123")));
        assertThat(
                variant.getParamList().get(1).getType(),
                is(equalTo(NameValuePair.TYPE_MULTIPART_DATA_PARAM)));
    }

    @Test
    void shouldInjectParamValueModificationInGeneralParam() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createMessage();
        String paramName = "person";
        String newValue = "injected";
        variant.setMessage(message);
        // When
        variant.setParameter(
                message,
                new NameValuePair(
                        NameValuePair.TYPE_MULTIPART_DATA_PARAM,
                        paramName,
                        DEFAULT_PARAM_CONTENT,
                        1),
                paramName,
                newValue);
        HttpMessage newMsg =
                createMessage(
                        newValue,
                        DEFAULT_FILE_NAME,
                        DEFAULT_CONTENT_TYPE,
                        DEFAULT_FILE_PARAM_CONTENT);
        // Then
        assertThat(
                message.getRequestBody().toString(), equalTo(newMsg.getRequestBody().toString()));
    }

    @Test
    void shouldInjectParamValueModificationInFileParam() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createMessage();
        String paramName = "somefile";
        String newValue = "injected";
        String origValue = "contents of the file";
        variant.setMessage(message);
        // When
        variant.setParameter(
                message,
                new NameValuePair(
                        NameValuePair.TYPE_MULTIPART_DATA_FILE_PARAM, paramName, origValue, 4),
                paramName,
                newValue);
        HttpMessage newMsg =
                createMessage(
                        DEFAULT_PARAM_CONTENT, DEFAULT_FILE_NAME, DEFAULT_CONTENT_TYPE, newValue);
        // Then
        assertThat(
                message.getRequestBody().toString(), equalTo(newMsg.getRequestBody().toString()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"injected", "inj", "injectedFileName", ""})
    void shouldInjectParamValueModificationInFileNameParam(String newValue) {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createMessage();
        String paramName = "somefile";
        variant.setMessage(message);
        // When
        variant.setParameter(
                message,
                new NameValuePair(
                        NameValuePair.TYPE_MULTIPART_DATA_FILE_NAME,
                        paramName,
                        DEFAULT_FILE_NAME,
                        2),
                paramName,
                newValue);
        HttpMessage newMsg =
                createMessage(
                        DEFAULT_PARAM_CONTENT,
                        newValue,
                        DEFAULT_CONTENT_TYPE,
                        DEFAULT_FILE_PARAM_CONTENT);
        // Then
        assertThat(
                message.getRequestBody().toString(), equalTo(newMsg.getRequestBody().toString()));
    }

    @Test
    void shouldInjectParamValueMultipleTimesModificationInFileNameParam() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createMessage();
        String paramName = "somefile";
        String newValue = "somefile9";
        variant.setMessage(message);
        // When
        InputVectorBuilder inputVectorBuilder = new InputVectorBuilder();
        for (int i = 0; i < 10; i++) {
            inputVectorBuilder.setNameAndValue(
                    new NameValuePair(
                            NameValuePair.TYPE_MULTIPART_DATA_FILE_NAME,
                            paramName,
                            DEFAULT_FILE_NAME,
                            2),
                    paramName,
                    PayloadFormat.ALREADY_ESCAPED,
                    newValue,
                    PayloadFormat.ALREADY_ESCAPED);
        }
        variant.setParameters(message, inputVectorBuilder.build());
        HttpMessage newMsg =
                createMessage(
                        DEFAULT_PARAM_CONTENT,
                        newValue,
                        DEFAULT_CONTENT_TYPE,
                        DEFAULT_FILE_PARAM_CONTENT);
        // Then
        assertThat(
                message.getRequestBody().toString(), equalTo(newMsg.getRequestBody().toString()));
    }

    private static Stream<Arguments> getArgumentsForMultipleModifications() {
        return Stream.of(
                Arguments.of("", "", "contents of the file"),
                Arguments.of("injF", "new contents file", "contents of the file"),
                Arguments.of("injection of new value", "new contents", "original contents"),
                Arguments.of("injectedFile", "new contents of the file", "contents of the file"),
                Arguments.of("file", "new content", ""));
    }

    @ParameterizedTest
    @MethodSource("getArgumentsForMultipleModifications")
    void shouldInjectParamValueMultipleTimesModifications(
            String newValue, String newContent, String origContent) {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createMessage();
        String paramName = "somefile";
        variant.setMessage(message);
        // When
        InputVectorBuilder inputVectorBuilder = new InputVectorBuilder();

        inputVectorBuilder.setNameAndValue(
                new NameValuePair(
                        NameValuePair.TYPE_MULTIPART_DATA_PARAM,
                        "person",
                        DEFAULT_PARAM_CONTENT,
                        1),
                "person",
                PayloadFormat.ALREADY_ESCAPED,
                newValue,
                PayloadFormat.ALREADY_ESCAPED);

        inputVectorBuilder.setNameAndValue(
                new NameValuePair(
                        NameValuePair.TYPE_MULTIPART_DATA_FILE_PARAM, paramName, origContent, 4),
                paramName,
                PayloadFormat.ALREADY_ESCAPED,
                newContent,
                PayloadFormat.ALREADY_ESCAPED);

        inputVectorBuilder.setNameAndValue(
                new NameValuePair(
                        NameValuePair.TYPE_MULTIPART_DATA_FILE_NAME,
                        paramName,
                        DEFAULT_FILE_NAME,
                        2),
                paramName,
                PayloadFormat.ALREADY_ESCAPED,
                newValue,
                PayloadFormat.ALREADY_ESCAPED);

        inputVectorBuilder.setNameAndValue(
                new NameValuePair(
                        NameValuePair.TYPE_MULTIPART_DATA_FILE_CONTENTTYPE,
                        paramName,
                        DEFAULT_CONTENT_TYPE,
                        3),
                paramName,
                PayloadFormat.ALREADY_ESCAPED,
                newValue,
                PayloadFormat.ALREADY_ESCAPED);
        variant.setParameters(message, inputVectorBuilder.build());
        HttpMessage newMsg = createMessage(newValue, newValue, newValue, newContent);
        // Then
        assertThat(
                message.getRequestBody().toString(), equalTo(newMsg.getRequestBody().toString()));
    }

    @Test
    void shouldInjectParamValueModificationInFileContentTypeParam() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createMessage();
        String paramName = "somefile";
        String newValue = "injected";
        variant.setMessage(message);
        // When
        variant.setParameter(
                message,
                new NameValuePair(
                        NameValuePair.TYPE_MULTIPART_DATA_FILE_CONTENTTYPE,
                        paramName,
                        DEFAULT_CONTENT_TYPE,
                        3),
                paramName,
                newValue);
        HttpMessage newMsg =
                createMessage(
                        DEFAULT_PARAM_CONTENT,
                        DEFAULT_FILE_NAME,
                        newValue,
                        DEFAULT_FILE_PARAM_CONTENT);
        // Then
        assertThat(
                message.getRequestBody().toString(), equalTo(newMsg.getRequestBody().toString()));
    }

    @Test
    void shouldReplaceNameAndValueOfGeneralParameter() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createMessage();
        variant.setMessage(message);
        // When
        variant.setParameter(message, variant.getParamList().get(0), "person[$ne]", "x");
        // Then
        assertThat(
                message.getRequestBody().toString(),
                is(equalTo(bodyWithNames("person[$ne]", "x", "somefile"))));
    }

    @Test
    void shouldReplaceNameAndValueWithEscapedParameter() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createMessage();
        variant.setMessage(message);
        // When
        variant.setEscapedParameter(message, variant.getParamList().get(0), "p", "");
        // Then
        assertThat(
                message.getRequestBody().toString(),
                is(equalTo(bodyWithNames("p", "", "somefile"))));
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 3})
    void shouldReplaceNameOfFileParameters(int index) {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createMessage();
        variant.setMessage(message);
        NameValuePair param = variant.getParamList().get(index);
        // When
        variant.setParameter(message, param, "somefile[]", param.getValue());
        // Then
        assertThat(
                message.getRequestBody().toString(),
                is(equalTo(bodyWithNames("person", DEFAULT_PARAM_CONTENT, "somefile[]"))));
    }

    @Test
    void shouldReplaceNamesOfSeveralParameters() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createMessage();
        variant.setMessage(message);
        List<NameValuePair> params = variant.getParamList();
        List<InputVector> vectors =
                List.of(
                        inputVector(params.get(3), "file2", DEFAULT_FILE_PARAM_CONTENT),
                        inputVector(params.get(0), "longer \"name\"", "v"),
                        inputVector(params.get(1), "file2", DEFAULT_FILE_NAME));
        // When
        variant.setParameters(message, vectors);
        // Then
        assertThat(
                message.getRequestBody().toString(),
                is(equalTo(bodyWithNames("longer %22name%22", "v", "file2"))));
    }

    @Test
    void shouldReplaceNameAfterFileName() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createBaseMessage();
        String body =
                """
                --------------------------d74496d66958873e\r
                Content-Disposition: form-data; filename="a.txt"; name="up"\r
                Content-Type: text/plain\r
                \r
                data\r
                --------------------------d74496d66958873e--\r
                """;
        message.setRequestBody(body);
        variant.setMessage(message);
        // When
        variant.setParameter(message, variant.getParamList().get(0), "up[0]", "../b.txt");
        // Then
        assertThat(
                message.getRequestBody().toString(),
                is(
                        equalTo(
                                body.replace("a.txt", "../b.txt")
                                        .replace("name=\"up\"", "name=\"up[0]\""))));
    }

    @Test
    void shouldEscapeReplacedName() {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createMessage();
        variant.setMessage(message);
        // When
        variant.setParameter(message, variant.getParamList().get(0), "a\"\r\nb%é", "v");
        // Then
        assertThat(
                message.getRequestBody().toString(),
                is(equalTo(bodyWithNames("a%22%0D%0Ab%é", "v", "somefile"))));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "person")
    void shouldKeepNameIfNullOrTheSame(String name) {
        // Given
        VariantMultipartFormParameters variant = new VariantMultipartFormParameters();
        HttpMessage message = createMessage();
        variant.setMessage(message);
        // When
        variant.setParameter(message, variant.getParamList().get(0), name, "v");
        // Then
        assertThat(
                message.getRequestBody().toString(),
                is(equalTo(bodyWithNames("person", "v", "somefile"))));
    }

    private static InputVector inputVector(NameValuePair param, String name, String value) {
        InputVectorBuilder builder = new InputVectorBuilder();
        builder.setNameAndValue(
                param, name, PayloadFormat.REQUIRES_ESCAPING, value, PayloadFormat.ALREADY_ESCAPED);
        return builder.build().get(0);
    }

    private static String bodyWithNames(String name, String value, String fileParamName) {
        return createMessage(
                        value, DEFAULT_FILE_NAME, DEFAULT_CONTENT_TYPE, DEFAULT_FILE_PARAM_CONTENT)
                .getRequestBody()
                .toString()
                .replace("name=\"person\"", "name=\"" + name + "\"")
                .replace("name=\"somefile\"", "name=\"" + fileParamName + "\"");
    }

    private static HttpMessage createBaseMessage() {
        HttpMessage message = new HttpMessage();
        try {
            message.setRequestHeader("GET / HTTP/1.1\r\n");
            message.getRequestHeader()
                    .setHeader(
                            HttpHeader.CONTENT_TYPE,
                            "multipart/form-data; boundary=------------------------d74496d66958873e");
        } catch (HttpMalformedHeaderException e) {
            throw new RuntimeException(e);
        }
        return message;
    }

    private static HttpMessage createMessage() {
        return createMessage(
                DEFAULT_PARAM_CONTENT,
                DEFAULT_FILE_NAME,
                DEFAULT_CONTENT_TYPE,
                DEFAULT_FILE_PARAM_CONTENT);
    }

    private static HttpMessage createMessage(
            String paramContent, String fileName, String contentType, String fileParamContent) {
        /*
         * --------------------------d74496d66958873e
         * Content-Disposition: form-data; name="person"
         *
         * anonymous
         * anonymous2
         * --------------------------d74496d66958873e
         * Content-Disposition: form-data; name="somefile"; filename="file.txt"
         * Content-Type: text/plain
         *
         * contents of the file
         * --------------------------d74496d66958873e--
         */
        HttpMessage message = createBaseMessage();
        StringBuilder bodySb = new StringBuilder(320);
        bodySb.append("--------------------------d74496d66958873e").append(CRLF);
        bodySb.append("Content-Disposition: form-data; name=\"person\"").append(CRLF);
        bodySb.append(CRLF);
        bodySb.append(paramContent).append(CRLF);
        bodySb.append("--------------------------d74496d66958873e").append(CRLF);
        bodySb.append("Content-Disposition: form-data; name=\"somefile\"; filename=\"")
                .append(fileName)
                .append("\"")
                .append(CRLF);
        bodySb.append("Content-Type: ").append(contentType).append(CRLF);
        bodySb.append(CRLF);
        bodySb.append(fileParamContent).append(CRLF);
        bodySb.append("--------------------------d74496d66958873e--").append(CRLF);
        message.setRequestBody(bodySb.toString());
        return message;
    }
}
