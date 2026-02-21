package com.espritwallet.utils;

import java.security.SecureRandom;

/**
 * OtpUtil – Generates secure 6-digit OTP codes.
 */
public class OtpUtil {

    private static final SecureRandom random = new SecureRandom();
    private static final int OTP_LENGTH = 6;

    /**
     * Generate a random 6-digit OTP code.
     */
    public static String generateOtp() {
        int otp = 100000 + random.nextInt(900000); // 100000–999999
        return String.valueOf(otp);
    }
}
