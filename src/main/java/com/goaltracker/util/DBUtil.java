package com.goaltracker.util;

import java.io.InputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

/**
 * Loads db.properties once and hands out JDBC connections.
 * Works with embedded H2 (default) or MySQL; the environment variables DB_URL, DB_USER and
 * DB_PASSWORD override the file, which is how the hosted version is configured.
 */
public final class DBUtil {
    private static final Properties PROPS = new Properties();
    private static final Logger LOGGER = Logger.getLogger(DBUtil.class.getName());
    private static final String URL;
    private static final HikariDataSource POOL;

    static {
        try (InputStream in = DBUtil.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in == null) throw new IOException("db.properties not found on classpath");
            PROPS.load(in);
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Could not load database configuration", e);
            throw new ExceptionInInitializerError(e);
        }
        URL = setting("DB_URL", "db.url");
        String user = setting("DB_USER", "db.user");
        String password = setting("DB_PASSWORD", "db.password");
        try {
            Class.forName(URL.startsWith("jdbc:h2:") ? "org.h2.Driver" : "com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            LOGGER.log(Level.SEVERE, "Could not load the configured JDBC driver", e);
            throw new ExceptionInInitializerError(e);
        }
        HikariConfig config = new HikariConfig();
        config.setPoolName("TempoPool");
        config.setJdbcUrl(URL);
        config.setUsername(user);
        config.setPassword(password);
        config.setMaximumPoolSize(parseIntegerSetting("db.pool.maximum", 10));
        config.setMinimumIdle(parseIntegerSetting("db.pool.minimum", 2));
        config.setConnectionTimeout(parseLongSetting("db.pool.connectionTimeout", 30000L));
        config.setIdleTimeout(parseLongSetting("db.pool.idleTimeout", 600000L));
        config.setMaxLifetime(parseLongSetting("db.pool.maxLifetime", 1800000L));
        config.setAutoCommit(true);
        POOL = new HikariDataSource(config);
    }

    private DBUtil() { }

    private static String setting(String envName, String propName) {
        String fromSystemProperty = System.getProperty("tempo." + propName);
        if (fromSystemProperty != null) return fromSystemProperty;
        String fromEnv = System.getenv(envName);
        return fromEnv != null && !fromEnv.isBlank() ? fromEnv : PROPS.getProperty(propName, "");
    }

    public static Connection getConnection() throws SQLException {
        return POOL.getConnection();
    }

    /** True for constraint violations (SQLSTATE class 23), e.g. a duplicate email, on both H2 and MySQL. */
    public static boolean isIntegrityViolation(SQLException e) {
        String state = e.getSQLState();
        return state != null && state.startsWith("23");
    }

    /** Releases the embedded H2 file on shutdown so a redeploy can reopen it. No-op for MySQL. */
    public static void shutdown() throws SQLException {
        POOL.close();
        if (URL.startsWith("jdbc:h2:")) {
            try (Connection c = DriverManager.getConnection(URL, setting("DB_USER", "db.user"),
                    setting("DB_PASSWORD", "db.password")); Statement st = c.createStatement()) {
                st.execute("SHUTDOWN");
            } catch (SQLException e) {
                LOGGER.log(Level.SEVERE, "Could not shut down the H2 database", e);
                throw e;
            }
        }
    }

    private static int parseIntegerSetting(String name, int fallback) {
        String value = setting("TEMPO_" + name.toUpperCase().replace('.', '_'), name);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            LOGGER.log(Level.WARNING, "Invalid pool setting " + name + "; using " + fallback);
            return fallback;
        }
    }

    private static long parseLongSetting(String name, long fallback) {
        String value = setting("TEMPO_" + name.toUpperCase().replace('.', '_'), name);
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException e) {
            LOGGER.log(Level.WARNING, "Invalid pool setting " + name + "; using " + fallback);
            return fallback;
        }
    }
}
