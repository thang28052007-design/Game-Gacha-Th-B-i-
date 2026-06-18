package com.gacha.server;

import com.gacha.server.config.AppConfig;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.*;

/**
 * DatabaseConnection provides a connection to the database (MySQL, PostgreSQL, or SQLite).
 * Reads configuration from config.properties via AppConfig.
 * Automatically initializes database schema if tables are missing.
 */
public class DatabaseConnection {

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            try {
                Class.forName("org.postgresql.Driver");
            } catch (ClassNotFoundException ex) {
                try {
                    Class.forName("org.sqlite.JDBC");
                } catch (ClassNotFoundException e3) {
                    System.err.println("[DatabaseConnection] JDBC Drivers not found.");
                }
            }
        }
    }

    public static Connection getConnection() throws SQLException {
        AppConfig config = AppConfig.getInstance();
        return DriverManager.getConnection(
            config.getDatabaseUrl(),
            config.getDatabaseUser(),
            config.getDatabasePassword()
        );
    }

    /**
     * Checks if the active database is MySQL.
     */
    public static boolean isMySQL() {
        return AppConfig.getInstance().getDatabaseUrl().contains("mysql");
    }

    /**
     * Checks if tables exist, and initializes the database from init_database.sql if they do not.
     */
    public static void initializeDatabase() {
        AppConfig config = AppConfig.getInstance();
        String url = config.getDatabaseUrl();

        // 1. If MySQL, try to auto-create the gacha_db database first
        if (isMySQL()) {
            System.out.println("[DatabaseConnection] Verifying MySQL database existence...");
            try {
                // Connect to MySQL root/server URL without database name to run CREATE DATABASE IF NOT EXISTS
                // Extract base URL, e.g. "jdbc:mysql://localhost:3306/gacha_db?params" -> "jdbc:mysql://localhost:3306/?params"
                String baseUrl = url;
                int dbSlashIndex = url.indexOf("/", 13); // Skip "jdbc:mysql://"
                if (dbSlashIndex != -1) {
                    int questionMarkIndex = url.indexOf("?", dbSlashIndex);
                    if (questionMarkIndex != -1) {
                        baseUrl = url.substring(0, dbSlashIndex + 1) + url.substring(questionMarkIndex);
                    } else {
                        baseUrl = url.substring(0, dbSlashIndex + 1);
                    }
                }
                
                try (Connection conn = DriverManager.getConnection(baseUrl, config.getDatabaseUser(), config.getDatabasePassword());
                     Statement stmt = conn.createStatement()) {
                    stmt.execute("CREATE DATABASE IF NOT EXISTS gacha_db");
                    System.out.println("[DatabaseConnection] Database 'gacha_db' verified/created.");
                }
            } catch (SQLException e) {
                System.err.println("[DatabaseConnection] WARNING: Failed to pre-create MySQL database: " + e.getMessage());
            }
        }

        System.out.println("[DatabaseConnection] Checking database tables...");
        try (Connection conn = getConnection()) {
            DatabaseMetaData meta = conn.getMetaData();
            
            boolean exists = false;
            try (ResultSet tables = meta.getTables(null, null, null, new String[]{"TABLE"})) {
                while (tables.next()) {
                    String tableName = tables.getString("TABLE_NAME");
                    if ("users".equalsIgnoreCase(tableName)) {
                        exists = true;
                        break;
                    }
                }
            }

            if (exists) {
                System.out.println("[DatabaseConnection] Tables already exist. Skipping initialization.");
                return;
            }

            System.out.println("[DatabaseConnection] Tables do not exist. Initializing database schema...");
            
            InputStream input = DatabaseConnection.class.getResourceAsStream("/init_database.sql");
            if (input == null) {
                input = DatabaseConnection.class.getClassLoader().getResourceAsStream("init_database.sql");
            }

            if (input == null) {
                System.err.println("[DatabaseConnection] ERROR: init_database.sql not found in resources!");
                return;
            }

            StringBuilder sb = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.trim().startsWith("--") || line.trim().isEmpty()) {
                        continue;
                    }
                    sb.append(line).append("\n");
                }
            }

            String[] statements = sb.toString().split(";");
            boolean isSqlite = url.contains("sqlite");
            boolean isMysql = isMySQL();

            try (Statement stmt = conn.createStatement()) {
                conn.setAutoCommit(false);
                for (String sql : statements) {
                    String trimmedSql = sql.trim();
                    if (!trimmedSql.isEmpty()) {
                        if (isSqlite) {
                            // Translate PostgreSQL DDL features to SQLite
                            trimmedSql = trimmedSql.replaceAll("(?i)SERIAL PRIMARY KEY", "INTEGER PRIMARY KEY AUTOINCREMENT");
                            trimmedSql = trimmedSql.replaceAll("(?i)CASCADE", "");
                        } else if (isMysql) {
                            // Translate PostgreSQL DDL features to MySQL
                            trimmedSql = trimmedSql.replaceAll("(?i)SERIAL PRIMARY KEY", "INT AUTO_INCREMENT PRIMARY KEY");
                            trimmedSql = trimmedSql.replaceAll("(?i)CASCADE", "");
                        }
                        stmt.execute(trimmedSql);
                    }
                }
                conn.commit();
                System.out.println("[DatabaseConnection] Database tables initialized successfully.");
            } catch (SQLException e) {
                conn.rollback();
                System.err.println("[DatabaseConnection] SQL Error executing init script: " + e.getMessage());
            }
        } catch (Exception e) {
            System.err.println("[DatabaseConnection] Database initialization failed: " + e.getMessage());
        }
    }
}
