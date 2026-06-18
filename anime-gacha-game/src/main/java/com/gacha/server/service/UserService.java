package com.gacha.server.service;

import com.gacha.common.protocol.UserDTO;
import com.gacha.server.dao.SystemLogDAO;
import com.gacha.server.dao.UserDAO;
import com.gacha.server.security.PasswordUtil;

import java.util.List;

/**
 * UserService handles business logic for user management (Admin only).
 * Provides CRUD operations with validation and logging.
 */
public class UserService {

    private final UserDAO userDAO;
    private final SystemLogDAO logDAO;

    public UserService() {
        this.userDAO = new UserDAO();
        this.logDAO = new SystemLogDAO();
    }

    /**
     * Get all users with pagination.
     */
    public List<UserDTO> findAll(int page, int pageSize) {
        return userDAO.findAll(page, pageSize);
    }

    /**
     * Find user by ID.
     */
    public UserDTO findById(int id) {
        return userDAO.findById(id);
    }

    /**
     * Find user by username.
     */
    public UserDTO findByUsername(String username) {
        return userDAO.findByUsername(username);
    }

    /**
     * Create a new user (Admin only).
     */
    public String createUser(UserDTO user, String adminUsername) {
        if (user.getUsername() == null || user.getUsername().trim().isEmpty()) {
            return "Username không được để trống.";
        }
        if (user.getPassword() == null || user.getPassword().length() < 4) {
            return "Password phải có ít nhất 4 ký tự.";
        }
        if (user.getRole() == null || (!user.getRole().equals("ADMIN") && !user.getRole().equals("USER"))) {
            return "Role phải là ADMIN hoặc USER.";
        }

        // Validate email format if provided
        if (user.getEmail() != null && !user.getEmail().trim().isEmpty()) {
            if (!user.getEmail().matches("^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}$")) {
                return "Email không đúng định dạng.";
            }
        }

        // Validate phone format if provided
        if (user.getPhone() != null && !user.getPhone().trim().isEmpty()) {
            if (!user.getPhone().matches("^[0-9]{9,15}$")) {
                return "Số điện thoại không đúng định dạng (9-15 chữ số).";
            }
        }

        // Check duplicate username
        if (userDAO.existsByUsername(user.getUsername().trim())) {
            return "Username '" + user.getUsername() + "' đã tồn tại.";
        }

        String passwordHash = PasswordUtil.hashPassword(user.getPassword());
        boolean success = userDAO.insert(user, passwordHash);
        if (success) {
            logDAO.log(adminUsername, "CREATE_USER", "Created user: " + user.getUsername() + " (role: " + user.getRole() + ")", "SUCCESS");
            return null; // null = no error
        }
        return "Lỗi khi tạo tài khoản.";
    }

    /**
     * Update user info (Admin only).
     */
    public String updateUser(UserDTO user, String adminUsername) {
        if (user.getId() <= 0) {
            return "User ID không hợp lệ.";
        }

        // Validate email format if provided
        if (user.getEmail() != null && !user.getEmail().trim().isEmpty()) {
            if (!user.getEmail().matches("^[\\w.-]+@[\\w.-]+\\.[a-zA-Z]{2,}$")) {
                return "Email không đúng định dạng.";
            }
        }

        // Validate phone format if provided
        if (user.getPhone() != null && !user.getPhone().trim().isEmpty()) {
            if (!user.getPhone().matches("^[0-9]{9,15}$")) {
                return "Số điện thoại không đúng định dạng (9-15 chữ số).";
            }
        }

        if (user.getGems() < 0) {
            return "Gems không được âm.";
        }

        boolean success = userDAO.update(user);
        if (success) {
            // Update password if provided
            if (user.getPassword() != null && !user.getPassword().trim().isEmpty()) {
                if (user.getPassword().length() < 4) {
                    return "Password mới phải có ít nhất 4 ký tự.";
                }
                String newHash = PasswordUtil.hashPassword(user.getPassword());
                userDAO.updatePassword(user.getId(), newHash);
            }
            logDAO.log(adminUsername, "UPDATE_USER", "Updated user: " + user.getUsername(), "SUCCESS");
            return null;
        }
        return "Lỗi khi cập nhật tài khoản.";
    }

    /**
     * Delete a user (Admin only).
     */
    public String deleteUser(int userId, String adminUsername) {
        UserDTO user = userDAO.findById(userId);
        if (user == null) {
            return "User ID không tồn tại.";
        }

        // Prevent admin from deleting their own account
        if (user.getUsername().equals(adminUsername)) {
            return "Không thể xoá tài khoản đang đăng nhập.";
        }

        boolean success = userDAO.delete(userId);
        if (success) {
            logDAO.log(adminUsername, "DELETE_USER", "Deleted user: " + user.getUsername() + " (ID: " + userId + ")", "SUCCESS");
            return null;
        }
        return "Lỗi khi xoá tài khoản.";
    }

    /**
     * Search users by keyword.
     */
    public List<UserDTO> search(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return userDAO.findAll(1, 100);
        }
        return userDAO.search(keyword.trim());
    }

    /**
     * Count total users.
     */
    public int count() {
        return userDAO.count();
    }

    /**
     * Get top users by power rating.
     */
    public List<UserDTO> getTopByPowerRating(int limit) {
        return userDAO.getTopByPowerRating(limit);
    }
}
