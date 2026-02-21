package com.espritwallet.security;

import java.time.LocalDate;
import java.util.regex.Pattern;

public class InputValidator {

    private static final Pattern IBAN_PATTERN = Pattern.compile("^[A-Z]{2}[0-9]{2}[A-Z0-9]{1,30}$");
    private static final double MAX_INTERBANK_LIMIT = 50000.0;
    private static final double MIN_AMOUNT = 500.0;

    public static boolean isValidIban(String iban) {
        if (iban == null) return false;
        String cleanIban = iban.replaceAll("\\s+", "");
        
        // Basic format check
        if (!IBAN_PATTERN.matcher(cleanIban).matches()) return false;

        // Country prefix check (Tunisia: TN)
        if (!cleanIban.startsWith("TN")) return false;

        // Length check (Tunisian IBAN is 24 characters)
        if (cleanIban.length() != 24) {
            System.err.println("[InputValidator] Invalid IBAN length: " + cleanIban.length() + " (Expected 24)");
            return false;
        }
        return true;
    }

    public static boolean isValidAmount(double amount, double balance, boolean isInterbank) {
        if (amount < MIN_AMOUNT) return false;
        if (amount > balance) return false;
        if (isInterbank && amount > MAX_INTERBANK_LIMIT) return false;
        return true;
    }

    public static boolean isValidExpiryDate(LocalDate expiryDate) {
        if (expiryDate == null) return false;
        LocalDate now = LocalDate.now();
        LocalDate maxDate = now.plusMonths(6);
        return expiryDate.isAfter(now) && expiryDate.isBefore(maxDate);
    }
}
