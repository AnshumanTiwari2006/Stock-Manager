package com.stockman.dao;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Opens JDBC connections to MySQL.
 *
 * Settings are read from src/main/resources/db.properties so you never have to
 * edit Java code to change the password. Environment variables DB_URL, DB_USER
 * and DB_PASSWORD override the file if they are set.
 */
public class DBConnection {

    private static final String URL;
    private static final String USER;
    private static final String PASSWORD;

    static {
        Properties p = new Properties();
        try (InputStream in = DBConnection.class.getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) p.load(in);
        } catch (Exception e) {
            System.err.println("[DBConnection] Could not read db.properties: " + e.getMessage());
        }
        URL      = pick("DB_URL",      p.getProperty("db.url",
                   "jdbc:mysql://127.0.0.1:3306/stock_db?useSSL=false&serverTimezone=Asia/Kolkata&allowPublicKeyRetrieval=true"));
        USER     = pick("DB_USER",     p.getProperty("db.user", "root"));
        PASSWORD = pick("DB_PASSWORD", p.getProperty("db.password", ""));
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("[DBConnection] MySQL driver not on classpath: " + e.getMessage());
        }
    }

    private static String pick(String env, String fallback) {
        String v = System.getenv(env);
        return (v != null && !v.isEmpty()) ? v : fallback;
    }

    private DBConnection() {}

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
