package com.gacha.server;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class DbTest {
    public static void main(String[] args) {
        System.out.println("Testing Database Connection...");
        try (Connection conn = DatabaseConnection.getConnection()) {
            System.out.println("Connection successful!");
            DatabaseMetaData meta = conn.getMetaData();
            System.out.println("Database Product Name: " + meta.getDatabaseProductName());
            
            // Check if table users exists
            try (ResultSet tables = meta.getTables(null, null, "users", null)) {
                if (tables.next()) {
                    System.out.println("Table 'users' exists!");
                } else {
                    System.out.println("Table 'users' does NOT exist. Creating table...");
                    try (Statement stmt = conn.createStatement()) {
                        stmt.execute("CREATE TABLE users (" +
                                     "username VARCHAR(100) PRIMARY KEY, " +
                                     "currency INT NOT NULL DEFAULT 1000, " +
                                     "gems INT NOT NULL DEFAULT 1000" +
                                     ")");
                        System.out.println("Table 'users' created successfully!");
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Database Connection Failed: " + e.getMessage());
        }
    }
}
