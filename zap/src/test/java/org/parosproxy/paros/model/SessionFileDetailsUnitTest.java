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
package org.parosproxy.paros.model;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.parosproxy.paros.db.DatabaseServer;

/** Unit test for {@link SessionFileDetails}. */
class SessionFileDetailsUnitTest {

    @TempDir Path tempFolder;

    @Test
    void shouldCalculateDataSizeIncludingCompanionFiles() throws Exception {
        // Given
        Files.write(tempFolder.resolve("test.session"), new byte[10]);
        Files.write(tempFolder.resolve("test.session.data"), new byte[100]);
        Path lobsDir = Files.createDirectory(tempFolder.resolve("test.session.lobs"));
        Files.write(lobsDir.resolve("lob1"), new byte[900]);
        Files.write(tempFolder.resolve("other.session.data"), new byte[500]);
        // When
        long size = SessionFileDetails.getDataSize(sessionFile());
        // Then
        assertThat(size, is(equalTo(1010L)));
    }

    @Test
    void shouldReadDetailsFromSessionDatabase() throws Exception {
        // Given
        createSessionDatabase(1000, 2000, 3000);
        // When
        SessionFileDetails details = SessionFileDetails.read(sessionFile(), null, null);
        // Then
        assertThat(details.isAvailable(), is(true));
        assertThat(details.getMessageCount(), is(equalTo(3)));
        assertThat(details.getStartTime(), is(equalTo(1000L)));
        assertThat(details.getEndTime(), is(equalTo(3000L)));
        assertFalse(
                new File(sessionFile().getAbsolutePath() + ".lck").exists(),
                "The session database should have been shut down.");
    }

    @Test
    void shouldReturnUnavailableDetailsIfSessionHasNoDatabase() throws Exception {
        // Given
        Files.write(sessionFile().toPath(), new byte[10]);
        // When
        SessionFileDetails details = SessionFileDetails.read(sessionFile(), null, null);
        // Then
        assertThat(details.isAvailable(), is(false));
        assertThat(details.getMessageCount(), is(equalTo(0)));
    }

    @Test
    void shouldReturnUnavailableDetailsIfCurrentSessionHasNoDatabaseServer() throws Exception {
        // Given
        createSessionDatabase(1000);
        // When
        SessionFileDetails details = SessionFileDetails.read(sessionFile(), sessionFile(), null);
        // Then
        assertThat(details.isAvailable(), is(false));
    }

    @Test
    void shouldNotShutdownSessionCurrentlyOpen() throws Exception {
        try (Connection connection = DriverManager.getConnection(sessionUrl(), "sa", "")) {
            try (Statement statement = connection.createStatement()) {
                statement.execute(
                        "CREATE TABLE HISTORY (HISTORYID INTEGER IDENTITY, TIMESENTMILLIS BIGINT)");
                statement.execute("INSERT INTO HISTORY (TIMESENTMILLIS) VALUES (1000)");
                statement.execute("INSERT INTO HISTORY (TIMESENTMILLIS) VALUES (2000)");
            }
            DatabaseServer databaseServer =
                    new DatabaseServer() {

                        @Override
                        public String getUrl() {
                            return sessionUrl();
                        }

                        @Override
                        public String getUser() {
                            return "sa";
                        }

                        @Override
                        public String getPassword() {
                            return "";
                        }
                    };

            // When
            SessionFileDetails details =
                    SessionFileDetails.read(sessionFile(), sessionFile(), databaseServer);

            // Then
            assertThat(details.getMessageCount(), is(equalTo(2)));
            try (Statement statement = connection.createStatement();
                    ResultSet rs = statement.executeQuery("SELECT COUNT(*) FROM HISTORY")) {
                assertTrue(rs.next());
                assertThat(rs.getInt(1), is(equalTo(2)));
            }

            try (Statement statement = connection.createStatement()) {
                statement.execute("SHUTDOWN");
            }
        }
    }

    private File sessionFile() {
        return tempFolder.resolve("test.session").toFile();
    }

    private String sessionUrl() {
        return "jdbc:hsqldb:file:" + sessionFile().getAbsolutePath();
    }

    private void createSessionDatabase(int... times) throws SQLException {
        try (Connection connection = DriverManager.getConnection(sessionUrl(), "sa", "")) {
            try (Statement statement = connection.createStatement()) {
                statement.execute(
                        "CREATE TABLE HISTORY (HISTORYID INTEGER IDENTITY, TIMESENTMILLIS BIGINT)");
                for (int time : times) {
                    statement.execute("INSERT INTO HISTORY (TIMESENTMILLIS) VALUES (" + time + ")");
                }
                statement.execute("SHUTDOWN");
            }
        }
    }
}
