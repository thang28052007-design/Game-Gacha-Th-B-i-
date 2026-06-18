package com.gacha.server.security;

import com.gacha.server.config.AppConfig;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Arrays;
import java.util.Base64;

/**
 * AESUtil provides AES encryption and decryption for sensitive data.
 * 
 * Used for: email addresses, phone numbers, and other personal information.
 * These fields need to be ENCRYPTED (not hashed) because we need to DECRYPT
 * them for display to authorized users.
 * 
 * AES is a symmetric encryption algorithm — the same key is used for
 * both encryption and decryption.
 */
public class AESUtil {

    private static final String ALGORITHM = "AES";

    /**
     * Derives a 128-bit AES key from the configured secret key string.
     */
    private static SecretKeySpec getKeySpec() {
        try {
            String configKey = AppConfig.getInstance().getAesKey();
            byte[] key = configKey.getBytes(StandardCharsets.UTF_8);
            MessageDigest sha = MessageDigest.getInstance("SHA-256");
            key = sha.digest(key);
            key = Arrays.copyOf(key, 16); // Use first 128 bits
            return new SecretKeySpec(key, ALGORITHM);
        } catch (Exception e) {
            throw new RuntimeException("Failed to derive AES key", e);
        }
    }

    /**
     * Encrypts a plain text string using AES.
     *
     * @param plainText The data to encrypt (e.g., email, phone number)
     * @return Base64-encoded encrypted string, or null if input is null/empty
     */
    public static String encrypt(String plainText) {
        if (plainText == null || plainText.trim().isEmpty()) {
            return null;
        }
        try {
            SecretKeySpec keySpec = getKeySpec();
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.ENCRYPT_MODE, keySpec);
            byte[] encrypted = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(encrypted);
        } catch (Exception e) {
            System.err.println("[AESUtil] Encryption error: " + e.getMessage());
            return null;
        }
    }

    /**
     * Decrypts an AES-encrypted Base64 string back to plain text.
     *
     * @param encryptedText The Base64-encoded encrypted string
     * @return The decrypted plain text, or null if input is null/empty
     */
    public static String decrypt(String encryptedText) {
        if (encryptedText == null || encryptedText.trim().isEmpty()) {
            return null;
        }
        try {
            SecretKeySpec keySpec = getKeySpec();
            Cipher cipher = Cipher.getInstance(ALGORITHM);
            cipher.init(Cipher.DECRYPT_MODE, keySpec);
            byte[] decrypted = cipher.doFinal(Base64.getDecoder().decode(encryptedText));
            return new String(decrypted, StandardCharsets.UTF_8);
        } catch (Exception e) {
            System.err.println("[AESUtil] Decryption error: " + e.getMessage());
            return null;
        }
    }
}
