package com.dssc.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Central JDBC connection factory.
 *
 * Connection values are never hard-coded in source control. They are read, in
 * order of priority, from:
 *   1. JVM system properties  (-Ddssc.db.url=... -Ddssc.db.user=... -Ddssc.db.password=...)
 *   2. Environment variables  (DSSC_DB_URL, DSSC_DB_USER, DSSC_DB_PASSWORD)
 *   3. Local development defaults (localhost:3306, root, empty password)
 *
 * Every DAO obtains its connection here, so changing the database location does
 * not require touching any SQL class. The caller always closes the connection
 * through try-with-resources.
 *
 * Flow: Controller -> Service -> DAO -> DatabaseConnection -> MySQL.
 */
public final class DatabaseConnection {

    private static final String DEFAULT_URL =
            "jdbc:mysql://localhost:3306/dssc_reservation_db"
                    + "?useSSL=false"
                    + "&allowPublicKeyRetrieval=true"
                    + "&serverTimezone=Asia/Manila"
                    + "&characterEncoding=UTF-8";

    private static final String URL = resolve("dssc.db.url", "DSSC_DB_URL", DEFAULT_URL);
    private static final String USERNAME = resolve("dssc.db.user", "DSSC_DB_USER", "root");
    private static final String PASSWORD = resolve("dssc.db.password", "DSSC_DB_PASSWORD", "");

    private DatabaseConnection() {
        // Utility class: no instances.
    }

    /**
     * Resolves one setting from a system property, then an environment
     * variable, then the supplied local default.
     */
    private static String resolve(String property, String environment, String fallback) {
        String value = System.getProperty(property);
        if (value != null && !value.isBlank()) {
            return value;
        }
        value = System.getenv(environment);
        if (value != null && !value.isBlank()) {
            return value;
        }
        return fallback;
    }

    /**
     * Opens a new JDBC connection to the reservation database.
     * Used by every DAO implementation; the driver is loaded lazily by JDBC 4.
     */
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USERNAME, PASSWORD);
    }

    /** True when the configured database answers a validation query. */
    public static boolean testConnection() {
        try (Connection connection = getConnection()) {
            return connection.isValid(3);
        } catch (SQLException exception) {
            return false;
        }
    }

    /** Human-readable target used by startup diagnostics (never the password). */
    public static String describeTarget() {
        return URL + " as " + USERNAME;
    }
}
