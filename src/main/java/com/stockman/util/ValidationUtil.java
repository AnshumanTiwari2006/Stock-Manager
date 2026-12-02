package com.stockman.util;

import java.util.regex.Pattern;

/**
 * Input validation and sanitization utilities.
 */
public class ValidationUtil {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    );
    private static final Pattern PHONE_PATTERN = Pattern.compile("^[0-9]{10,15}$");
    private static final Pattern PINCODE_PATTERN = Pattern.compile("^[0-9]{6}$");
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9_]{3,50}$");

    private ValidationUtil() {}

    /** Checks if a string is null, empty, or only whitespace. */
    public static boolean isEmpty(String s) {
        return s == null || s.trim().isEmpty();
    }

    /** Returns a trimmed string, or empty string if null. */
    public static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    /** Sanitizes a string for safe HTML output (prevents XSS). */
    public static String escapeHtml(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;");
    }

    /** Validates an email address. */
    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    /** Validates a phone number (10-15 digits). */
    public static boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone.trim()).matches();
    }

    /** Validates an Indian pincode (6 digits). */
    public static boolean isValidPincode(String pincode) {
        return pincode != null && PINCODE_PATTERN.matcher(pincode.trim()).matches();
    }

    /** Validates a username (3-50 chars, alphanumeric + underscore). */
    public static boolean isValidUsername(String username) {
        return username != null && USERNAME_PATTERN.matcher(username.trim()).matches();
    }

    /** Validates a password (minimum 6 characters). */
    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6;
    }

    /** Safely parses an integer, returning the default value on failure. */
    public static int parseInt(String s, int defaultValue) {
        if (s == null || s.isEmpty()) return defaultValue;
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    /** Safely parses a double, returning the default value on failure. */
    public static double parseDouble(String s, double defaultValue) {
        if (s == null || s.isEmpty()) return defaultValue;
        try {
            return Double.parseDouble(s.trim());
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }
}
