package com.gacha.server.entity;

import jakarta.persistence.*;
import java.sql.Timestamp;

/**
 * UserEntity maps to the 'users' table in the database.
 * Used exclusively on the server side for Hibernate ORM.
 */
@Entity
@Table(name = "users")
public class UserEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private int id;

    @Column(name = "username", unique = true, nullable = false, length = 100)
    private String username;

    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Column(name = "email_encrypted", length = 500)
    private String emailEncrypted;

    @Column(name = "phone_encrypted", length = 500)
    private String phoneEncrypted;

    @Column(name = "role", nullable = false, length = 20)
    private String role = "USER";

    @Column(name = "gems", nullable = false)
    private int gems = 1000;

    @Column(name = "currency", nullable = false)
    private int currency = 1000;

    @Column(name = "account_level", nullable = false)
    private int accountLevel = 1;

    @Column(name = "power_rating", nullable = false)
    private int powerRating = 0;

    @Column(name = "login_attempts", nullable = false)
    private int loginAttempts = 0;

    @Column(name = "locked_until")
    private Timestamp lockedUntil;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "created_at", nullable = false, insertable = false, updatable = false)
    private Timestamp createdAt;

    public UserEntity() {}

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getEmailEncrypted() { return emailEncrypted; }
    public void setEmailEncrypted(String emailEncrypted) { this.emailEncrypted = emailEncrypted; }

    public String getPhoneEncrypted() { return phoneEncrypted; }
    public void setPhoneEncrypted(String phoneEncrypted) { this.phoneEncrypted = phoneEncrypted; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public int getGems() { return gems; }
    public void setGems(int gems) { this.gems = gems; }

    public int getCurrency() { return currency; }
    public void setCurrency(int currency) { this.currency = currency; }

    public int getAccountLevel() { return accountLevel; }
    public void setAccountLevel(int accountLevel) { this.accountLevel = accountLevel; }

    public int getPowerRating() { return powerRating; }
    public void setPowerRating(int powerRating) { this.powerRating = powerRating; }

    public int getLoginAttempts() { return loginAttempts; }
    public void setLoginAttempts(int loginAttempts) { this.loginAttempts = loginAttempts; }

    public Timestamp getLockedUntil() { return lockedUntil; }
    public void setLockedUntil(Timestamp lockedUntil) { this.lockedUntil = lockedUntil; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }
}
