package com.skillswap.database;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Creates JDBC connections with DriverManager.
 * Settings come from db.properties (on the classpath) and can be overridden by environment variables.
 * With JDBC 4+ the MySQL driver registers itself, so no Class.forName(...) is needed.
 */
public final class DBConnection {
    private static final Properties PROPS = loadProperties();

    private DBConnection() { }

    private static Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream in = DBConnection.class.getResourceAsStream("/db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException e) {
            System.out.println("Warning: could not read db.properties: " + e.getMessage());
        }
        return props;
    }

    private static String setting(String envName, String propName, String fallback) {
        String fromEnv = System.getenv(envName);
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv;
        }
        return PROPS.getProperty(propName, fallback);
    }

    /** Callers MUST close the returned connection (use try-with-resources). */
    public static Connection getConnection() throws SQLException {
        String url = setting("SKILLSWAP_DB_URL", "db.url", "jdbc:mysql://localhost:3306/skillswap");
        String user = setting("SKILLSWAP_DB_USER", "db.user", "root");
        String password = setting("SKILLSWAP_DB_PASSWORD", "db.password", "");
        return DriverManager.getConnection(url, user, password);
    }

    /** Row count of one of OUR OWN fixed table names (never user input, so it is safe to concatenate). */
    public static int countRows(String tableName) throws SQLException {
        String sql = "SELECT COUNT(*) FROM " + tableName;
        try (Connection con = getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }
}
