package com.gacha.server.config;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * AppConfig reads application configuration from config.properties file.
 * Avoids hardcoding database connections, ports, and security keys.
 */
public class AppConfig {
    private static AppConfig instance;
    private final Properties properties;

    private AppConfig() {
        properties = new Properties();
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("config.properties")) {
            if (input != null) {
                properties.load(input);
                System.out.println("[AppConfig] Configuration loaded successfully.");
            } else {
                System.err.println("[AppConfig] config.properties not found, using defaults.");
                setDefaults();
            }
        } catch (IOException e) {
            System.err.println("[AppConfig] Error loading config: " + e.getMessage());
            setDefaults();
        }
    }

    private void setDefaults() {
        properties.setProperty("server.host", "localhost");
        properties.setProperty("server.port", "9020");
        properties.setProperty("server.max.clients", "10");
        properties.setProperty("database.url", "jdbc:postgresql://localhost:5432/gacha_db");
        properties.setProperty("database.user", "postgres");
        properties.setProperty("database.password", "postgres");
        properties.setProperty("security.aes.key", "GachaGame2026AES!");
        properties.setProperty("security.max.login.attempts", "5");
        properties.setProperty("security.lockout.minutes", "15");
    }

    public static synchronized AppConfig getInstance() {
        if (instance == null) {
            instance = new AppConfig();
        }
        return instance;
    }

    public String getServerHost() {
        return properties.getProperty("server.host", "localhost");
    }

    public int getServerPort() {
        return Integer.parseInt(properties.getProperty("server.port", "9020"));
    }

    public int getMaxClients() {
        return Integer.parseInt(properties.getProperty("server.max.clients", "10"));
    }

    public String getDatabaseUrl() {
        return properties.getProperty("database.url");
    }

    public String getDatabaseUser() {
        return properties.getProperty("database.user");
    }

    public String getDatabasePassword() {
        return properties.getProperty("database.password");
    }

    public String getAesKey() {
        return properties.getProperty("security.aes.key");
    }

    public int getMaxLoginAttempts() {
        return Integer.parseInt(properties.getProperty("security.max.login.attempts", "5"));
    }

    public int getLockoutMinutes() {
        return Integer.parseInt(properties.getProperty("security.lockout.minutes", "15"));
    }
}
