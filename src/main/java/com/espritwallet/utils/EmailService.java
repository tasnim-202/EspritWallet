package com.espritwallet.utils;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * EmailService – Sends OTP emails via a local PHP Mailer script (XAMPP).
 * The PHP script must be accessible at the configured URL.
 */
public class EmailService {

    /** URL to the PHP Mailer script hosted on XAMPP's Apache. */
    private static final String PHP_MAILER_URL = "http://localhost/espritwallet/send_otp.php";

    /**
     * Sends an OTP code to the specified email address.
     *
     * @param toEmail   recipient email address
     * @param otpCode   the 6-digit OTP code
     * @param purpose   "EMAIL_VERIFICATION" or "LOGIN_2FA"
     * @return true if the PHP script returned success
     */
    public static boolean sendOtp(String toEmail, String otpCode, String purpose) {
        try {
            URL url = new URL(PHP_MAILER_URL);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
            conn.setDoOutput(true);
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(10000);

            // Build POST body
            String postData = "email=" + java.net.URLEncoder.encode(toEmail, "UTF-8")
                    + "&otp=" + java.net.URLEncoder.encode(otpCode, "UTF-8")
                    + "&purpose=" + java.net.URLEncoder.encode(purpose, "UTF-8");

            // Send request
            try (OutputStream os = conn.getOutputStream()) {
                os.write(postData.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }

            // Read response
            int responseCode = conn.getResponseCode();
            if (responseCode == 200) {
                BufferedReader reader = new BufferedReader(
                        new InputStreamReader(conn.getInputStream()));
                String response = reader.readLine();
                reader.close();
                System.out.println("📧 Email service response: " + response);
                return response != null && response.contains("success");
            } else {
                System.err.println("❌ Email service returned HTTP " + responseCode);
            }
            conn.disconnect();
        } catch (Exception e) {
            System.err.println("❌ Failed to send OTP email: " + e.getMessage());
            e.printStackTrace();
        }
        return false;
    }
}
