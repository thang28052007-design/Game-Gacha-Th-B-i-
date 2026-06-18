package com.gacha.server.dao;

import com.gacha.common.protocol.UserDTO;
import com.gacha.server.DatabaseConnection;
import com.gacha.server.security.AESUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * UserDAO handles all database operations for the users table.
 * Implements CRUD operations: findAll, findById, findByUsername, insert, update, delete, search.
 * Email and phone fields are stored encrypted (AES) in the database.
 */
public class UserDAO {

    /**
     * Find all users with pagination.
     */
    public List<UserDTO> findAll(int page, int pageSize) {
        List<UserDTO> users = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY id ASC LIMIT ? OFFSET ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, pageSize);
            stmt.setInt(2, (page - 1) * pageSize);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    users.add(mapResultSetToUser(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO] findAll error: " + e.getMessage());
        }
        return users;
    }

    /**
     * Find user by ID.
     */
    public UserDTO findById(int id) {
        String sql = "SELECT * FROM users WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO] findById error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Find user by username.
     */
    public UserDTO findByUsername(String username) {
        String sql = "SELECT * FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return mapResultSetToUser(rs);
                }
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO] findByUsername error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Get the stored password hash for authentication.
     */
    public String getPasswordHash(String username) {
        String sql = "SELECT password_hash FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getString("password_hash");
                }
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO] getPasswordHash error: " + e.getMessage());
        }
        return null;
    }

    /**
     * Insert a new user. Email and phone are encrypted before storage.
     */
    public boolean insert(UserDTO user, String passwordHash) {
        String sql = "INSERT INTO users (username, password_hash, email_encrypted, phone_encrypted, role, gems, account_level) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, user.getUsername());
            stmt.setString(2, passwordHash);
            stmt.setString(3, user.getEmail() != null ? AESUtil.encrypt(user.getEmail()) : null);
            stmt.setString(4, user.getPhone() != null ? AESUtil.encrypt(user.getPhone()) : null);
            stmt.setString(5, user.getRole() != null ? user.getRole() : "USER");
            stmt.setInt(6, user.getGems() > 0 ? user.getGems() : 1000);
            stmt.setInt(7, user.getAccountLevel() > 0 ? user.getAccountLevel() : 1);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[UserDAO] insert error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Update user profile (does NOT update password — use updatePassword for that).
     */
    public boolean update(UserDTO user) {
        String sql = "UPDATE users SET email_encrypted = ?, phone_encrypted = ?, role = ?, " +
                     "gems = ?, account_level = ?, status = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, user.getEmail() != null ? AESUtil.encrypt(user.getEmail()) : null);
            stmt.setString(2, user.getPhone() != null ? AESUtil.encrypt(user.getPhone()) : null);
            stmt.setString(3, user.getRole());
            stmt.setInt(4, user.getGems());
            stmt.setInt(5, user.getAccountLevel());
            stmt.setString(6, user.getStatus() != null ? user.getStatus() : "ACTIVE");
            stmt.setInt(7, user.getId());
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[UserDAO] update error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Update user password hash.
     */
    public boolean updatePassword(int userId, String newPasswordHash) {
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, newPasswordHash);
            stmt.setInt(2, userId);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[UserDAO] updatePassword error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Delete user by ID (soft delete by changing status, or hard delete).
     */
    public boolean delete(int id) {
        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[UserDAO] delete error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Search users by keyword (matches username or role).
     */
    public List<UserDTO> search(String keyword) {
        List<UserDTO> users = new ArrayList<>();
        String sql = "SELECT * FROM users WHERE LOWER(username) LIKE ? OR LOWER(role) LIKE ? ORDER BY id ASC";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            String pattern = "%" + keyword.toLowerCase() + "%";
            stmt.setString(1, pattern);
            stmt.setString(2, pattern);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    users.add(mapResultSetToUser(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO] search error: " + e.getMessage());
        }
        return users;
    }

    /**
     * Count total number of users.
     */
    public int count() {
        String sql = "SELECT COUNT(*) FROM users";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO] count error: " + e.getMessage());
        }
        return 0;
    }

    /**
     * Increment login attempts counter.
     */
    public void incrementLoginAttempts(String username) {
        String sql = "UPDATE users SET login_attempts = login_attempts + 1 WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[UserDAO] incrementLoginAttempts error: " + e.getMessage());
        }
    }

    /**
     * Reset login attempts counter after successful login.
     */
    public void resetLoginAttempts(String username) {
        String sql = "UPDATE users SET login_attempts = 0, locked_until = NULL, status = 'ACTIVE' WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[UserDAO] resetLoginAttempts error: " + e.getMessage());
        }
    }

    /**
     * Lock account temporarily for a specified duration.
     */
    public void lockAccount(String username, Timestamp until) {
        String sql = "UPDATE users SET locked_until = ?, status = 'LOCKED' WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setTimestamp(1, until);
            stmt.setString(2, username);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[UserDAO] lockAccount error: " + e.getMessage());
        }
    }

    /**
     * Update gems for a user.
     */
    public boolean updateGems(String username, int gems) {
        String sql = "UPDATE users SET gems = ? WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, gems);
            stmt.setString(2, username);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[UserDAO] updateGems error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Update power rating for a user.
     */
    public boolean updatePowerRating(String username, int powerRating) {
        String sql = "UPDATE users SET power_rating = ? WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, powerRating);
            stmt.setString(2, username);
            return stmt.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[UserDAO] updatePowerRating error: " + e.getMessage());
            return false;
        }
    }

    /**
     * Check if a user exists by username.
     */
    public boolean existsByUsername(String username) {
        String sql = "SELECT 1 FROM users WHERE username = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, username);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO] existsByUsername error: " + e.getMessage());
        }
        return false;
    }

    /**
     * Get top N users by power rating for leaderboard.
     */
    public List<UserDTO> getTopByPowerRating(int limit) {
        List<UserDTO> users = new ArrayList<>();
        String sql = "SELECT * FROM users ORDER BY power_rating DESC LIMIT ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, limit);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    users.add(mapResultSetToUser(rs));
                }
            }
        } catch (SQLException e) {
            System.err.println("[UserDAO] getTopByPowerRating error: " + e.getMessage());
        }
        return users;
    }

    /**
     * Maps a ResultSet row to a UserDTO object.
     * Decrypts email and phone fields for display.
     */
    private UserDTO mapResultSetToUser(ResultSet rs) throws SQLException {
        UserDTO user = new UserDTO();
        user.setId(rs.getInt("id"));
        user.setUsername(rs.getString("username"));
        // Decrypt email and phone for display
        user.setEmail(AESUtil.decrypt(rs.getString("email_encrypted")));
        user.setPhone(AESUtil.decrypt(rs.getString("phone_encrypted")));
        user.setRole(rs.getString("role"));
        user.setGems(rs.getInt("gems"));
        user.setAccountLevel(rs.getInt("account_level"));
        user.setPowerRating(rs.getInt("power_rating"));
        user.setLoginAttempts(rs.getInt("login_attempts"));
        Timestamp lockedUntil = rs.getTimestamp("locked_until");
        user.setLockedUntil(lockedUntil != null ? lockedUntil.toString() : null);
        user.setStatus(rs.getString("status"));
        Timestamp createdAt = rs.getTimestamp("created_at");
        user.setCreatedAt(createdAt != null ? createdAt.toString() : null);
        return user;
    }
}
