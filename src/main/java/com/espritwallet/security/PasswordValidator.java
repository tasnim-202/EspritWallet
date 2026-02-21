package com.espritwallet.security;

/**
 * PasswordValidator – Enforces strong password rules.
 * Rules: min 8 chars, at least 1 uppercase, 1 lowercase, 1 digit.
 */
public class PasswordValidator {

    private static final int MIN_LENGTH = 8;

    /**
     * Validates a password against security rules.
     * @return null if valid, or an error message describing the failure.
     */
    public static String validate(String password) {
        if (password == null || password.length() < MIN_LENGTH) {
            return "Le mot de passe doit contenir au moins " + MIN_LENGTH + " caractères.";
        }
        if (!password.matches(".*[A-Z].*")) {
            return "Le mot de passe doit contenir au moins une lettre majuscule.";
        }
        if (!password.matches(".*[a-z].*")) {
            return "Le mot de passe doit contenir au moins une lettre minuscule.";
        }
        if (!password.matches(".*\\d.*")) {
            return "Le mot de passe doit contenir au moins un chiffre.";
        }
        return null; // Valid
    }

    /**
     * Returns true if password meets all requirements.
     */
    public static boolean isValid(String password) {
        return validate(password) == null;
    }
}
