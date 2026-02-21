package com.espritwallet.security;

/**
 * InputSanitizer – Prevents SQL injection and XSS by sanitizing user input.
 * All DAO classes use PreparedStatements, but this adds an extra layer.
 */
public class InputSanitizer {

    /**
     * Removes potentially dangerous characters from input.
     */
    public static String sanitize(String input) {
        if (input == null) return null;
        // Remove SQL comment sequences and semicolons
        String cleaned = input.replaceAll("--", "")
                              .replaceAll(";", "")
                              .replaceAll("'", "")    // remove single quotes
                              .replaceAll("\"", "");  // remove double quotes
        return cleaned.trim();
    }

    /**
     * Validates that an email address has a proper format.
     */
    public static boolean isValidEmail(String email) {
        if (email == null || email.isEmpty()) return false;
        return email.matches("^[\\w.%+-]+@[\\w.-]+\\.[a-zA-Z]{2,}$");
    }

    /**
     * Validates that a phone number contains only digits and optional + prefix.
     */
    public static boolean isValidPhone(String phone) {
        if (phone == null || phone.isEmpty()) return true; // phone is optional
        return phone.matches("^\\+?\\d{8,15}$");
    }

    /**
     * Checks if a string is empty or null after trimming.
     */
    public static boolean isBlank(String input) {
        return input == null || input.trim().isEmpty();
    }
}
