package com.stockman.util;

import org.mindrot.jbcrypt.BCrypt;

/**
 * Utility class for password hashing and verification using BCrypt.
 * Cost factor of 10 provides a good balance between security and performance.
 */
public class PasswordUtil {

    private static final int COST_FACTOR = 10;

    private PasswordUtil() {}

    /** Hashes a plain-text password using BCrypt. */
    public static String hash(String plainPassword) {
        return BCrypt.hashpw(plainPassword, BCrypt.gensalt(COST_FACTOR));
    }

    /** Verifies a plain-text password against a BCrypt hash. */
    public static boolean verify(String plainPassword, String hashedPassword) {
        if (plainPassword == null || hashedPassword == null) return false;
        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (IllegalArgumentException e) {
            // Hash is not a valid BCrypt string -- might be a legacy plain-text password
            return plainPassword.equals(hashedPassword);
        }
    }

    /** Checks if a password hash is a valid BCrypt hash (starts with $2a$ or $2b$). */
    public static boolean isBCryptHash(String hash) {
        return hash != null && (hash.startsWith("$2a$") || hash.startsWith("$2b$"));
    }
}
