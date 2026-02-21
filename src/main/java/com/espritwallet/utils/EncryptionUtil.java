package com.espritwallet.utils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

public class EncryptionUtil {
    
    /**
     * Generate SHA-256 hash of input string
     */
    public static String hashSHA256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes());
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }

    /**
     * Verify SHA-256 hash
     */
    public static boolean verifySHA256(String input, String hash) {
        return hashSHA256(input).equals(hash);
    }

    /**
     * Generate SHA-1 hash (for digital signature)
     */
    public static String hashSHA1(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            byte[] hash = digest.digest(input.getBytes());
            return Base64.getEncoder().encodeToString(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-1 algorithm not found", e);
        }
    }

    /**
     * Simple XOR encryption for sensitive data
     */
    public static String encrypt(String text, String key) {
        StringBuilder encrypted = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            encrypted.append((char) (text.charAt(i) ^ key.charAt(i % key.length())));
        }
        return Base64.getEncoder().encodeToString(encrypted.toString().getBytes());
    }

    /**
     * Simple XOR decryption for sensitive data
     */
    public static String decrypt(String encryptedText, String key) {
        byte[] decodedBytes = Base64.getDecoder().decode(encryptedText);
        String decoded = new String(decodedBytes);
        StringBuilder decrypted = new StringBuilder();
        for (int i = 0; i < decoded.length(); i++) {
            decrypted.append((char) (decoded.charAt(i) ^ key.charAt(i % key.length())));
        }
        return decrypted.toString();
    }

    /**
     * Generate MD5 hash (quick checksum)
     */
    public static String hashMD5(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            byte[] hash = digest.digest(input.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("MD5 algorithm not found", e);
        }
    }
}
