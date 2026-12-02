package com.stockman.dao;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Opens connections to the SQLite database file.
 *
 * Where is the file?  (first one that is set wins)
 *   1. environment variable  STOCKMANAGER_DB
 *   2. db.file in src/main/resources/db.properties  (deploy.bat fills this in for you)
 *   3. default: <your home folder>/StockManager/stockmanager.db
 *
 * If the file does not exist yet (or is empty), the tables and demo data are created
 * automatically from /db/schema.sql and /db/seed.sql. Delete the file to start fresh.
 */
public class DBConnection {

    private static final String DB_PATH;
    private static final Properties OPTIONS = new Properties();
    private static volatile boolean ready = false;

    static {
        Properties p = new Properties();
        try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) p.load(in);
        } catch (Exception e) {
            System.err.println("[DBConnection] Could not read db.properties: " + e.getMessage());
        }
        String path = System.getenv("STOCKMANAGER_DB");
        if (path == null || path.trim().isEmpty()) path = p.getProperty("db.file", "").trim();
        if (path.isEmpty()) path = "${user.home}/StockManager/stockmanager.db";
        path = path.replace("${user.home}", System.getProperty("user.home"))
                   .replace("${catalina.base}", System.getProperty("catalina.base", "."));
        DB_PATH = new File(path).getAbsolutePath();

        // SQLite connection settings
        OPTIONS.setProperty("foreign_keys", "true");              // enforce FOREIGN KEY rules
        OPTIONS.setProperty("busy_timeout", "10000");             // wait (not fail) if another request is writing
        OPTIONS.setProperty("journal_mode", "WAL");               // readers don't block the writer
        OPTIONS.setProperty("transaction_mode", "IMMEDIATE");     // a transaction locks for writing at once (no double-selling stock)
        OPTIONS.setProperty("date_string_format", "yyyy-MM-dd HH:mm:ss");
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            System.err.println("[DBConnection] sqlite-jdbc jar is missing from WEB-INF/lib");
        }
    }

    private DBConnection() {}

    public static String getDatabasePath() {
        return DB_PATH;
    }

    public static Connection getConnection() throws SQLException {
        if (!ready) initialise();
        return DriverManager.getConnection("jdbc:sqlite:" + DB_PATH, OPTIONS);
    }

    /** Creates the folder, tables and demo data the first time. */
    private static synchronized void initialise() throws SQLException {
        if (ready) return;
        File f = new File(DB_PATH);
        if (f.getParentFile() != null) f.getParentFile().mkdirs();
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + DB_PATH, OPTIONS)) {
            boolean hasTables;
            try (ResultSet rs = c.createStatement().executeQuery(
                    "SELECT COUNT(*) FROM sqlite_master WHERE type='table' AND name='users'")) {
                hasTables = rs.next() && rs.getInt(1) > 0;
            }
            if (!hasTables) {
                System.out.println("[DBConnection] Creating new database at " + DB_PATH);
                runScript(c, "/db/schema.sql");
                runScript(c, "/db/seed.sql");
            }
            migrate(c);
        }
        System.out.println("[DBConnection] Using SQLite database " + DB_PATH);
        ready = true;
    }

    /** Small, safe upgrades for database files created by an older version of the app. */
    private static void migrate(Connection c) throws SQLException {
        addColumnIfMissing(c, "products", "discount_percent", "INTEGER NOT NULL DEFAULT 0");
        addColumnIfMissing(c, "order_items", "list_price", "REAL");
        addColumnIfMissing(c, "order_items", "discount_percent", "INTEGER NOT NULL DEFAULT 0");
    }

    private static void addColumnIfMissing(Connection c, String table, String column, String type) throws SQLException {
        try (ResultSet rs = c.createStatement().executeQuery("PRAGMA table_info(" + table + ")")) {
            while (rs.next()) if (column.equalsIgnoreCase(rs.getString("name"))) return;
        }
        c.createStatement().execute("ALTER TABLE " + table + " ADD COLUMN " + column + " " + type);
    }

    /** Runs a .sql file from the classpath, statement by statement, in one transaction. */
    static void runScript(Connection c, String resource) throws SQLException {
        String sql;
        try (InputStream in = DBConnection.class.getResourceAsStream(resource)) {
            if (in == null) throw new SQLException("Missing " + resource);
            StringBuilder sb = new StringBuilder();
            try (BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = r.readLine()) != null) {
                    String t = line.trim();
                    if (t.startsWith("--")) continue;          // skip comment lines
                    sb.append(line).append('\n');
                }
            }
            sql = sb.toString();
        } catch (java.io.IOException e) {
            throw new SQLException("Cannot read " + resource, e);
        }
        boolean auto = c.getAutoCommit();
        c.setAutoCommit(false);
        try (Statement st = c.createStatement()) {
            for (String s : split(sql)) st.execute(s);
            c.commit();
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(auto);
        }
    }

    /** Splits on ';' that are outside quotes. */
    private static List<String> split(String sql) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuote = false;
        for (int i = 0; i < sql.length(); i++) {
            char ch = sql.charAt(i);
            if (!inQuote && ch == '-' && i + 1 < sql.length() && sql.charAt(i + 1) == '-') {
                while (i < sql.length() && sql.charAt(i) != '\n') i++;   // skip "-- comment" to end of line
                cur.append('\n');
                continue;
            }
            if (ch == '\'') inQuote = !inQuote;
            if (ch == ';' && !inQuote) {
                if (cur.toString().trim().length() > 0) out.add(cur.toString().trim());
                cur.setLength(0);
            } else cur.append(ch);
        }
        if (cur.toString().trim().length() > 0) out.add(cur.toString().trim());
        return out;
    }
}
