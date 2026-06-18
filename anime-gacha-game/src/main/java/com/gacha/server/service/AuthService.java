package com.gacha.server.service;

import com.gacha.common.protocol.UserDTO;
import com.gacha.server.config.AppConfig;
import com.gacha.server.dao.SystemLogDAO;
import com.gacha.server.dao.UserDAO;
import com.gacha.server.security.AESUtil;
import com.gacha.server.security.PasswordUtil;

import java.sql.Timestamp;

/**
 * AuthService handles authentication, registration, and account security.
 * - Password hashing with SHA-256 + salt
 * - Login attempt tracking
 * - Account lockout after too many failed attempts
 * - Default admin/user account creation on first startup
 */
public class AuthService {

    private final UserDAO userDAO;
    private final SystemLogDAO logDAO;

    public AuthService() {
        this.userDAO = new UserDAO();
        this.logDAO = new SystemLogDAO();
    }

    /**
     * Result of a login attempt.
     */
    public static class LoginResult {
        public final boolean success;
        public final String message;
        public final UserDTO user;
        public final String role;

        public LoginResult(boolean success, String message, UserDTO user) {
            this.success = success;
            this.message = message;
            this.user = user;
            this.role = user != null ? user.getRole() : null;
        }
    }

    /**
     * Authenticate a user with username and password.
     * Checks: account existence, account lock status, password hash, login attempts.
     */
    public LoginResult login(String username, String password) {
        if (username == null || username.trim().isEmpty()) {
            return new LoginResult(false, "Username không được để trống.", null);
        }
        if (password == null || password.trim().isEmpty()) {
            return new LoginResult(false, "Password không được để trống.", null);
        }

        username = username.trim();

        // Check if user exists
        UserDTO user = userDAO.findByUsername(username);
        if (user == null) {
            logDAO.log(username, "LOGIN", "User not found", "FAILED");
            return new LoginResult(false, "Tài khoản không tồn tại.", null);
        }



        // Check if account is locked
        if (user.getLockedUntil() != null && !user.getLockedUntil().isEmpty()) {
            try {
                Timestamp lockTime = Timestamp.valueOf(user.getLockedUntil());
                if (lockTime.after(new Timestamp(System.currentTimeMillis()))) {
                    logDAO.log(username, "LOGIN", "Account locked until " + user.getLockedUntil(), "FAILED");
                    return new LoginResult(false, 
                        "Tài khoản bị khoá tạm thời. Vui lòng thử lại sau " + 
                        AppConfig.getInstance().getLockoutMinutes() + " phút.", null);
                } else {
                    // Lock expired, reset
                    userDAO.resetLoginAttempts(username);
                    user.setLoginAttempts(0);
                    user.setLockedUntil(null);
                    user.setStatus("ACTIVE");
                }
            } catch (Exception e) {
                // Invalid timestamp format, reset lock
                userDAO.resetLoginAttempts(username);
                user.setLoginAttempts(0);
                user.setLockedUntil(null);
                user.setStatus("ACTIVE");
            }
        }

        String storedHash = userDAO.getPasswordHash(username);
        if (storedHash == null || !PasswordUtil.verifyPassword(password, storedHash)) {
            // Wrong password — increment login attempts
            userDAO.incrementLoginAttempts(username);
            
            int maxAttempts = AppConfig.getInstance().getMaxLoginAttempts();
            int currentAttempts = user.getLoginAttempts() + 1;
            
            if (currentAttempts >= maxAttempts) {
                // Lock account
                int lockMinutes = AppConfig.getInstance().getLockoutMinutes();
                Timestamp lockUntil = new Timestamp(
                    System.currentTimeMillis() + (lockMinutes * 60 * 1000L));
                userDAO.lockAccount(username, lockUntil);
                logDAO.log(username, "LOGIN", "Account locked after " + maxAttempts + " failed attempts", "FAILED");
                return new LoginResult(false, 
                    "Sai mật khẩu " + maxAttempts + " lần! Tài khoản bị khoá " + lockMinutes + " phút.", null);
            }

            logDAO.log(username, "LOGIN", "Wrong password (attempt " + currentAttempts + "/" + maxAttempts + ")", "FAILED");
            return new LoginResult(false, 
                "Sai mật khẩu! Còn " + (maxAttempts - currentAttempts) + " lần thử.", null);
        }

        // Successful login — reset login attempts
        userDAO.resetLoginAttempts(username);
        
        // Refresh user data after reset
        user = userDAO.findByUsername(username);
        
        logDAO.log(username, "LOGIN", "Login successful (role: " + user.getRole() + ")", "SUCCESS");
        return new LoginResult(true, "Đăng nhập thành công!", user);
    }

    /**
     * Register a new user account.
     */
    public LoginResult register(String username, String password, String email, String phone) {
        if (username == null || username.trim().isEmpty()) {
            return new LoginResult(false, "Username không được để trống.", null);
        }
        if (password == null || password.length() < 4) {
            return new LoginResult(false, "Password phải có ít nhất 4 ký tự.", null);
        }

        username = username.trim();

        // Check if username already exists
        if (userDAO.existsByUsername(username)) {
            return new LoginResult(false, "Tên đăng nhập đã tồn tại.", null);
        }

        // Hash password
        String passwordHash = PasswordUtil.hashPassword(password);

        // Create user DTO
        UserDTO newUser = new UserDTO();
        newUser.setUsername(username);
        newUser.setEmail(email);
        newUser.setPhone(phone);
        newUser.setRole("USER");
        newUser.setGems(1000);
        newUser.setAccountLevel(1);

        boolean inserted = userDAO.insert(newUser, passwordHash);
        if (inserted) {
            logDAO.log(username, "REGISTER", "New account created", "SUCCESS");
            UserDTO createdUser = userDAO.findByUsername(username);
            return new LoginResult(true, "Đăng ký thành công!", createdUser);
        } else {
            logDAO.log(username, "REGISTER", "Registration failed", "FAILED");
            return new LoginResult(false, "Đăng ký thất bại. Vui lòng thử lại.", null);
        }
    }

    /**
     * Initialize default accounts on first server startup.
     * Creates admin and user1 accounts if they don't exist.
     */
    public void initializeDefaultUsers() {
        // Create admin account
        if (!userDAO.existsByUsername("admin")) {
            UserDTO admin = new UserDTO();
            admin.setUsername("admin");
            admin.setEmail("admin@gacha.com");
            admin.setPhone("0123456789");
            admin.setRole("ADMIN");
            admin.setGems(99999);
            admin.setAccountLevel(99);

            String hash = PasswordUtil.hashPassword("admin123");
            userDAO.insert(admin, hash);
            System.out.println("[AuthService] Default admin account created (admin/admin123)");
            logDAO.log("SYSTEM", "INIT", "Default admin account created", "SUCCESS");
        }

        // Create default user account
        if (!userDAO.existsByUsername("user1")) {
            UserDTO user = new UserDTO();
            user.setUsername("user1");
            user.setEmail("user1@gacha.com");
            user.setPhone("0987654321");
            user.setRole("USER");
            user.setGems(1000);
            user.setAccountLevel(1);

            String hash = PasswordUtil.hashPassword("user123");
            userDAO.insert(user, hash);
            System.out.println("[AuthService] Default user account created (user1/user123)");
            logDAO.log("SYSTEM", "INIT", "Default user account created", "SUCCESS");
        }
    }
}
