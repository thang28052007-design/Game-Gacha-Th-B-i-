package com.gacha.common.protocol;

import java.io.Serializable;

/**
 * Data Transfer Object for User entity.
 * Used to transfer user data between client and server.
 * 
 * Note: passwordHash is never sent to client.
 * email and phone are stored encrypted in database,
 * but transmitted decrypted to authorized users.
 */
public class UserDTO implements Serializable {
    private int id;
    private String username;
    private String password;       // Only used for login/register requests (plain text, never stored)
    private String email;          // Decrypted for display, encrypted in DB
    private String phone;          // Decrypted for display, encrypted in DB
    private String role;           // "ADMIN" or "USER"
    private int gems;
    private int accountLevel;
    private int powerRating;
    private int loginAttempts;
    private String lockedUntil;    // Timestamp string or null
    private String createdAt;      // Timestamp string
    private String status;         // "ACTIVE" or "LOCKED"

    public UserDTO() {}

    public UserDTO(String username, String password, String role) {
        this.username = username;
        this.password = password;
        this.role = role;
    }

    // --- Getters and Setters ---

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public int getGems() { return gems; }
    public void setGems(int gems) { this.gems = gems; }

    public int getAccountLevel() { return accountLevel; }
    public void setAccountLevel(int accountLevel) { this.accountLevel = accountLevel; }

    public int getPowerRating() { return powerRating; }
    public void setPowerRating(int powerRating) { this.powerRating = powerRating; }

    public int getLoginAttempts() { return loginAttempts; }
    public void setLoginAttempts(int loginAttempts) { this.loginAttempts = loginAttempts; }

    public String getLockedUntil() { return lockedUntil; }
    public void setLockedUntil(String lockedUntil) { this.lockedUntil = lockedUntil; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    @Override
    public String toString() {
        return "UserDTO{" +
                "id=" + id +
                ", username='" + username + '\'' +
                ", role='" + role + '\'' +
                ", gems=" + gems +
                ", accountLevel=" + accountLevel +
                ", powerRating=" + powerRating +
                '}';
    }
}
