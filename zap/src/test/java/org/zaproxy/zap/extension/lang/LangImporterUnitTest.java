/*
 * Zed Attack Proxy (ZAP) and its related class files.
 *
 * ZAP is an HTTP/HTTPS proxy for assessing web application security.
 *
 * Copyright 2015 The ZAP Development Team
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
package org.zaproxy.zap.extension.lang;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.parosproxy.paros.Constant;

/** Unit test for {@link LangImporter}. */
class LangImporterUnitTest {

    @Test
    void shouldIncludeMessagesFiles() {
        // Given
        String[] resourceFiles = {
            "Messages.properties",
            "Messages_en.properties",
            "Messages_en_GB.properties",
            "Messages_ar_SA.properties",
            "Messages_fil_PH.properties",
            "Messages_zh_CN.properties",
        };
        // When
        Pattern pattern = LangImporter.createIncludedFilesPattern();
        // Then
        for (String file : resourceFiles) {
            assertThat(file, pattern.matcher(file).matches(), is(equalTo(true)));
        }
    }

    @Test
    void shouldNotMatchOtherFilesThanMessagesFiles() {
        // Given
        String[] resourceFiles = {"OtherFile_ar_SA.properties", "messages.properties"};
        // When
        Pattern pattern = LangImporter.createIncludedFilesPattern();
        // Then
        for (String file : resourceFiles) {
            assertThat(file, pattern.matcher(file).matches(), is(equalTo(false)));
        }
    }

    @Test
    void shouldNotWriteFilesOutsideInstallDir(@TempDir Path tempDir) throws IOException {
        // Given
        Path installDir = Files.createDirectories(tempDir.resolve("install"));
        Path outsideDir = Files.createDirectories(tempDir.resolve("outside"));
        Path outsideFile = outsideDir.resolve("Messages.properties");
        Files.writeString(outsideFile, "original", StandardCharsets.UTF_8);

        Path languagePack = tempDir.resolve("traversal.zaplang");
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(languagePack))) {
            zos.putNextEntry(new ZipEntry("Messages.properties"));
            zos.write("valid".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
            zos.putNextEntry(new ZipEntry("../outside/Messages.properties"));
            zos.write("escaped".getBytes(StandardCharsets.UTF_8));
            zos.closeEntry();
        }

        String oldInstallDir = Constant.getZapInstall();
        Constant.setZapInstall(installDir.toString());
        try {
            // When
            String message = LangImporter.importLanguagePack(languagePack.toString());
            // Then
            assertThat(message, is(equalTo("options.lang.importer.dialog.message.success")));
            assertThat(
                    Files.readString(
                            installDir.resolve("Messages.properties"), StandardCharsets.UTF_8),
                    is(equalTo("valid")));
            assertThat(
                    Files.readString(outsideFile, StandardCharsets.UTF_8), is(equalTo("original")));
        } finally {
            if (oldInstallDir != null) {
                Constant.setZapInstall(oldInstallDir);
            }
        }
    }
}
