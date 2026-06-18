package com.gacha.server.dao;

import com.gacha.server.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SystemLogDAO handles logging of all system activities to the system_logs table.
 * Logs include: login, CRUD operations, import/export, errors, etc.
 * 
 * Log format: timestamp | username | action | detail | status
 * Example: 2026-06-19 10:30:22 | admin | CREATE_CARD | Created card HD_C7 | SUCCESS
 */
public class SystemLogDAO {

    /**
     * Insert a log entry.
     *
     * @param username The user performing the action (can be null for system events)
     * @param action   The action type (e.g., LOGIN, CREATE_CARD, DELETE_USER, EXPORT_XML)
     * @param detail   Detailed description of the action
     * @param status   Result status (SUCCESS, FAILED, ERROR)
     */
    public void log(String username, String action, String detail, String status) {
        String sql = "INSERT INTO system_logs (username, action, detail, status) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.setString(2, action);
            stmt.setString(3, detail);
            stmt.setString(4, status);
            stmt.executeUpdate();
        } catch (SQLException e) {
            // Fallback to console if DB logging fails
            System.err.println("[SystemLogDAO] " + 
                new Timestamp(System.currentTimeMillis()) + " | " + 
                username + " | " + action + " | " + detail + " | " + status);
            System.err.println("[SystemLogDAO] DB log error: " + e.getMessage());
        }
    }

    /**
     * Find all log entries with pagination (newest first).
     */
    public List<Map<String, Object>> findAll(int page, int pageSize) {
        List<Map<String, Object>> logs = new ArrayList<>();
        String sql = "SELECT * FROM system_logs ORDER BY log_timestamp DESC LIMIT ? OFFSET ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, pageSize);
            stmt.setInt(2, (page - 1) * pageSize);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> entry = new HashMap<>();
                    entry.put("id", rs.getInt("id"));
                    entry.put("timestamp", rs.getTimestamp("log_timestamp").toString());
                    entry.put("username", rs.getString("username"));
                    entry.put("action", rs.getString("action"));
                    entry.put("detail", rs.getString("detail"));
                    entry.put("status", rs.getString("status"));
                    logs.add(entry);
                }
            }
        } catch (SQLException e) {
            System.err.println("[SystemLogDAO] findAll error: " + e.getMessage());
        }
        return logs;
    }

    /**
     * Count total log entries.
     */
    public int count() {
        String sql = "SELECT COUNT(*) FROM system_logs";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("[SystemLogDAO] count error: " + e.getMessage());
        }
        return 0;
    }
}
