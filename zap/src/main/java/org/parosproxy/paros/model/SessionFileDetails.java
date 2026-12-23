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

import java.io.File;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Objects;
import org.parosproxy.paros.db.DatabaseServer;

/**
 * Details of a session file, shown while choosing a session to open.
 *
 * <p>Provides the size of the files that make up the session and information about the messages
 * recorded in the session's database.
 *
 * @since 2.18.0
 */
public final class SessionFileDetails {

    private static final String HISTORY_DETAILS_QUERY =
            "SELECT COUNT(*), MIN(TIMESENTMILLIS), MAX(TIMESENTMILLIS) FROM HISTORY";

    private static final String[] DATABASE_FILE_EXTENSIONS = {
        ".properties", ".script", ".data", ".log"
    };

    private static final SessionFileDetails EMPTY = new SessionFileDetails(false, 0, 0, 0);

    private final boolean available;
    private final int messageCount;
    private final long startTime;
    private final long endTime;

    private SessionFileDetails(boolean available, int messageCount, long startTime, long endTime) {
        this.available = available;
        this.messageCount = messageCount;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    /**
     * Gets the total size, in bytes, of the files that make up the given session.
     *
     * <p>Besides the session file itself, this includes its companion files (e.g. the database
     * files).
     *
     * @param sessionFile the session file.
     * @return the total size, in bytes.
     */
    public static long getDataSize(File sessionFile) {
        File file = Objects.requireNonNull(sessionFile, "sessionFile").getAbsoluteFile();
        File parent = file.getParentFile();
        if (parent == null) {
            return file.isFile() ? file.length() : 0;
        }
        String name = file.getName();
        File[] files = parent.listFiles();
        if (files == null) {
            return 0;
        }
        long size = 0;
        for (File child : files) {
            String childName = child.getName();
            if (childName.equals(name) || childName.startsWith(name + ".")) {
                size += getSize(child);
            }
        }
        return size;
    }

    private static long getSize(File file) {
        if (file.isFile()) {
            return file.length();
        }
        File[] files = file.listFiles();
        if (files == null) {
            return 0;
        }
        long size = 0;
        for (File child : files) {
            size += getSize(child);
        }
        return size;
    }

    /**
     * Reads the details of the given session.
     *
     * <p>The details of a session that is currently open are read through the given database
     * server, so that the open session is not shut down.
     *
     * @param sessionFile the session file to read.
     * @param openSessionFile the session file currently open, may be {@code null}.
     * @param openDatabaseServer the database server of the session currently open, may be {@code
     *     null}.
     * @return the details read, never {@code null}.
     * @throws SQLException if an error occurred while reading the session's database.
     */
    public static SessionFileDetails read(
            File sessionFile, File openSessionFile, DatabaseServer openDatabaseServer)
            throws SQLException {
        Objects.requireNonNull(sessionFile, "sessionFile");

        if (isSameFile(sessionFile, openSessionFile)) {
            if (openDatabaseServer == null) {
                return EMPTY;
            }
            return read(
                    openDatabaseServer.getUrl(),
                    openDatabaseServer.getUser(),
                    openDatabaseServer.getPassword());
        }

        if (!hasDatabase(sessionFile)) {
            return EMPTY;
        }

        return read(
                "jdbc:hsqldb:file:"
                        + sessionFile.getAbsolutePath()
                        + ";readonly=true;shutdown=true",
                "sa",
                "");
    }

    private static SessionFileDetails read(String url, String user, String password)
            throws SQLException {
        try (Connection connection =
                        DriverManager.getConnection(url, user, password == null ? "" : password);
                Statement statement = connection.createStatement()) {
            statement.setQueryTimeout(30);
            try (ResultSet rs = statement.executeQuery(HISTORY_DETAILS_QUERY)) {
                if (rs.next()) {
                    return new SessionFileDetails(true, rs.getInt(1), rs.getLong(2), rs.getLong(3));
                }
            }
        }
        return EMPTY;
    }

    private static boolean hasDatabase(File sessionFile) {
        String fileName = sessionFile.getAbsolutePath();
        for (String extension : DATABASE_FILE_EXTENSIONS) {
            if (new File(fileName + extension).isFile()) {
                return true;
            }
        }
        return false;
    }

    private static boolean isSameFile(File file, File other) {
        if (file == null || other == null) {
            return false;
        }
        try {
            return file.getCanonicalFile().equals(other.getCanonicalFile());
        } catch (IOException e) {
            return file.getAbsoluteFile().equals(other.getAbsoluteFile());
        }
    }

    /**
     * Tells whether or not the details are available.
     *
     * @return {@code true} if the details are available, {@code false} otherwise.
     */
    public boolean isAvailable() {
        return available;
    }

    /**
     * Gets the number of requests/responses recorded in the session.
     *
     * @return the number of messages.
     */
    public int getMessageCount() {
        return messageCount;
    }

    /**
     * Gets the time of the first recorded message.
     *
     * @return the time, in milliseconds since the epoch, or {@code 0} if unknown.
     */
    public long getStartTime() {
        return startTime;
    }

    /**
     * Gets the time of the last recorded message.
     *
     * @return the time, in milliseconds since the epoch, or {@code 0} if unknown.
     */
    public long getEndTime() {
        return endTime;
    }
}
