package com.thapar.tasks.util;

import com.thapar.tasks.exception.DataAccessException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.logging.Logger;

/** Gives out JDBC connections and creates the tables on first run. */
public final class DBUtil {

    private static final Logger LOG = AppLogger.get();
    private static String url;

    private DBUtil() { }

    public static void init() {
        url = "jdbc:sqlite:" + Config.get("db.file");
        String sql = readSchema();
        try (Connection con = getConnection();
             Statement st = con.createStatement()) {
            for (String part : sql.split(";")) {
                if (!part.trim().isEmpty()) {
                    st.execute(part);
                }
            }
            LOG.info("Database ready: " + url);
        } catch (SQLException e) {
            throw new DataAccessException("Could not create tables", e);
        }
    }

    public static Connection getConnection() throws SQLException {
        Properties p = new Properties();
        p.setProperty("foreign_keys", "true");   // SQLite needs this to enforce FOREIGN KEYs
        return DriverManager.getConnection(url, p);
    }

    // Reads schema.sql from resources using a character stream
    private static String readSchema() {
        StringBuilder sb = new StringBuilder();
        try (InputStream in = DBUtil.class.getResourceAsStream("/schema.sql");
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().startsWith("--")) {
                    sb.append(line).append('\n');
                }
            }
        } catch (IOException | NullPointerException e) {
            throw new IllegalStateException("Could not read schema.sql", e);
        }
        return sb.toString();
    }
}
