package com.espritwallet.utils;

import com.espritwallet.model.User;

/**
 * SessionManager – Holds the current logged-in user and OTP context.
 * Simple singleton pattern for JavaFX desktop app.
 */
public class SessionManager {

    private static User currentUser;
    private static String otpPurpose;

    public static User getCurrentUser() { return currentUser; }
    public static void setCurrentUser(User user) { currentUser = user; }

    public static String getOtpPurpose() { return otpPurpose; }
    public static void setOtpPurpose(String purpose) { otpPurpose = purpose; }

    public static void clearSession() {
        currentUser = null;
        otpPurpose = null;
    }

    public static boolean isLoggedIn() {
        return currentUser != null;
    }
}
