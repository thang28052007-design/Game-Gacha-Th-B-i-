package com.gacha.server.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * PasswordUtil provides password hashing and verification using SHA-256 with salt.
 * 
 * Hash vs Encryption:
 * - Hash is ONE-WAY: you cannot reverse a hash to get the original password.
 * - Encryption is TWO-WAY: you can decrypt to get the original data.
 * - Passwords should be HASHED (not encrypted) because even admins should not know user passwords.
 * - Sensitive data (email, phone) should be ENCRYPTED so it can be decrypted when needed.
 */
public class PasswordUtil {

    private static final int SALT_LENGTH = 16;

    /**
     * Generates a random salt for password hashing.
     */
    private static byte[] generateSalt() {
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[SALT_LENGTH];
        random.nextBytes(salt);
        return salt;
    }

    /**
     * Hashes a password using SHA-256 with a random salt.
     * Format: base64(salt):base64(hash)
     *
     * @param plainPassword The plain text password to hash
     * @return The hashed password string in format "salt:hash"
     */
    public static String hashPassword(String plainPassword) {
        try {
            byte[] salt = generateSalt();
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            byte[] hashedBytes = md.digest(plainPassword.getBytes(StandardCharsets.UTF_8));

            String saltBase64 = Base64.getEncoder().encodeToString(salt);
            String hashBase64 = Base64.getEncoder().encodeToString(hashedBytes);

            return saltBase64 + ":" + hashBase64;
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available", e);
        }
    }

    /**
     * Verifies a plain password against a stored hash.
     *
     * @param plainPassword The plain text password entered by user
     * @param storedHash    The stored hash string in format "salt:hash"
     * @return true if the password matches, false otherwise
     */
    public static boolean verifyPassword(String plainPassword, String storedHash) {
        try {
            String[] parts = storedHash.split(":");
            if (parts.length != 2) {
                return false;
            }

            byte[] salt = Base64.getDecoder().decode(parts[0]);
            String expectedHash = parts[1];

            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt);
            byte[] hashedBytes = md.digest(plainPassword.getBytes(StandardCharsets.UTF_8));
            String actualHash = Base64.getEncoder().encodeToString(hashedBytes);

            return expectedHash.equals(actualHash);
        } catch (Exception e) {
            System.err.println("[PasswordUtil] Error verifying password: " + e.getMessage());
            return false;
        }
    }
}
