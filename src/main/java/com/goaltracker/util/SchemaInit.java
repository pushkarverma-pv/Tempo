package com.goaltracker.util;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Runs schema.sql (from the classpath) at startup so no manual database setup is needed. */
public final class SchemaInit {
    private static final Logger LOGGER = Logger.getLogger(SchemaInit.class.getName());

    private SchemaInit() { }

    public static void run() throws SQLException, IOException {
        LOGGER.info("Initializing database schema");
        try {
            List<String> statements = loadStatements("/schema.sql");
            try (Connection c = DBUtil.getConnection(); Statement st = c.createStatement()) {
                for (String sql : statements) {
                    if (isIndexStatement(sql) && indexExists(c, sql)) continue;
                    st.execute(sql);
                }
            }
            LOGGER.info("Database schema initialized");
        } catch (SQLException | IOException e) {
            LOGGER.log(Level.SEVERE, "Database schema initialization failed", e);
            throw e;
        }
    }

    /** Splits the script on semicolons, ignoring "--" comment lines. */
    static List<String> loadStatements(String resource) throws IOException {
        StringBuilder script = new StringBuilder();
        try (InputStream in = SchemaInit.class.getResourceAsStream(resource)) {
            if (in == null) throw new IOException(resource + " not found on classpath");
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                if (!line.trim().startsWith("--")) script.append(line).append('\n');
            }
        }
        List<String> result = new ArrayList<>();
        for (String part : script.toString().split(";")) {
            if (!part.isBlank()) result.add(part.trim());
        }
        return result;
    }

    private static boolean isIndexStatement(String sql) {
        return sql.toUpperCase().startsWith("CREATE INDEX ");
    }

    private static boolean indexExists(Connection connection, String sql) throws SQLException {
        String[] words = sql.trim().split("\\s+");
        if (words.length < 4) return false;
        String indexName = words[2];
        DatabaseMetaData meta = connection.getMetaData();
        try (ResultSet tables = meta.getTables(null, null, "%", new String[]{"TABLE"})) {
            while (tables.next()) {
                String tableCatalog = tables.getString("TABLE_CAT");
                String tableSchema = tables.getString("TABLE_SCHEM");
                String tableName = tables.getString("TABLE_NAME");
                try (ResultSet indexes = meta.getIndexInfo(tableCatalog, tableSchema, tableName, false, false)) {
                    while (indexes.next()) {
                        String name = indexes.getString("INDEX_NAME");
                        if (name != null && name.equalsIgnoreCase(indexName)) return true;
                    }
                }
            }
        }
        return false;
    }
}
