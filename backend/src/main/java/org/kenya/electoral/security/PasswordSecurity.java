package org.kenya.electoral.security;

import org.kenya.electoral.util.CryptoUtil;

import java.security.MessageDigest;

/**
 * Handles password hashing and constant-time verification.
 */
public class PasswordSecurity {

    /**
     * Hashes a plain-text password combined with a salt using SHA-256.
     */
    public static String hashPassword(String password, String salt) {
        if (password == null) password = "";
        if (salt == null) salt = "";
        return CryptoUtil.sha256Hex(password + ":" + salt);
    }

    /**
     * Verifies that the entered password matches the stored hash in constant time.
     */
    public static boolean verifyPassword(String password, String salt, String expectedHash) {
        if (expectedHash == null || expectedHash.isEmpty()) return false;
        String calculated = hashPassword(password, salt);
        return MessageDigest.isEqual(calculated.getBytes(), expectedHash.getBytes());
    }
}
