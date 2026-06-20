package com.gacha.server.config;

import com.gacha.server.entity.*;
import org.hibernate.SessionFactory;
import org.hibernate.boot.registry.StandardServiceRegistryBuilder;
import org.hibernate.cfg.Configuration;
import org.hibernate.cfg.Environment;
import org.hibernate.service.ServiceRegistry;

import java.util.Properties;

/**
 * HibernateUtil programmatically creates and configures the SessionFactory.
 * Dynamically binds configuration based on AppConfig JDBC settings (MySQL, PostgreSQL, SQLite).
 */
public class HibernateUtil {
    private static SessionFactory sessionFactory;

    public static synchronized SessionFactory getSessionFactory() {
        if (sessionFactory == null) {
            try {
                AppConfig config = AppConfig.getInstance();
                Configuration configuration = new Configuration();

                Properties settings = new Properties();
                String dbUrl = config.getDatabaseUrl();

                settings.put(Environment.URL, dbUrl);
                settings.put(Environment.USER, config.getDatabaseUser());
                settings.put(Environment.PASS, config.getDatabasePassword());

                // Set dynamic dialect and driver based on the connection string prefix
                if (dbUrl.contains("mysql")) {
                    settings.put(Environment.DRIVER, "com.mysql.cj.jdbc.Driver");
                    settings.put(Environment.DIALECT, "org.hibernate.dialect.MySQLDialect");
                } else if (dbUrl.contains("postgresql")) {
                    settings.put(Environment.DRIVER, "org.postgresql.Driver");
                    settings.put(Environment.DIALECT, "org.hibernate.dialect.PostgreSQLDialect");
                } else if (dbUrl.contains("sqlite")) {
                    settings.put(Environment.DRIVER, "org.sqlite.JDBC");
                    settings.put(Environment.DIALECT, "org.hibernate.community.dialect.SQLiteDialect");
                } else {
                    System.err.println("[HibernateUtil] Unknown database vendor in URL. Hibernate might fail.");
                }

                // General connection pool and basic configurations
                settings.put(Environment.SHOW_SQL, "false");
                settings.put(Environment.FORMAT_SQL, "true");
                settings.put(Environment.CURRENT_SESSION_CONTEXT_CLASS, "thread");
                
                // Let DatabaseConnection handle creation first; Hibernate will auto-validate/minor update
                settings.put(Environment.HBM2DDL_AUTO, "update");

                configuration.setProperties(settings);

                // Register Entities
                configuration.addAnnotatedClass(UserEntity.class);
                configuration.addAnnotatedClass(CardEntity.class);
                configuration.addAnnotatedClass(InventoryEntity.class);
                configuration.addAnnotatedClass(PlayerLineupEntity.class);
                configuration.addAnnotatedClass(SystemLogEntity.class);

                ServiceRegistry serviceRegistry = new StandardServiceRegistryBuilder()
                        .applySettings(configuration.getProperties()).build();

                sessionFactory = configuration.buildSessionFactory(serviceRegistry);
                System.out.println("[HibernateUtil] SessionFactory initialized successfully.");
            } catch (Exception e) {
                System.err.println("[HibernateUtil] SessionFactory initialization failed!");
                e.printStackTrace();
            }
        }
        return sessionFactory;
    }

    public static void shutdown() {
        if (sessionFactory != null) {
            sessionFactory.close();
            System.out.println("[HibernateUtil] SessionFactory closed.");
        }
    }
}
