package com.espritwallet.utils;

import java.time.LocalDate;
import java.util.regex.Pattern;

public class ValidationUtil {
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "^[A-Za-z0-9+_.-]+@(.+)$");
    private static final Pattern PHONE_PATTERN = Pattern.compile(
            "^[+]?[0-9]{10,}$");

    /**
     * Validate check amount
     */
    public static boolean isValidAmount(double amount) {
        return amount > 0 && amount < 1000000;
    }

    /**
     * Validate check number (unique identifier)
     */
    public static boolean isValidCheckNumber(String checkNumber) {
        return checkNumber != null && !checkNumber.trim().isEmpty() && checkNumber.length() <= 50;
    }

    /**
     * Validate beneficiary name
     */
    public static boolean isValidBeneficiaryName(String name) {
        return name != null && !name.trim().isEmpty() && name.length() >= 2 && name.length() <= 100;
    }

    /**
     * Validate account number (Tunisian format)
     */
    public static boolean isValidAccountNumber(String account) {
        return account != null && !account.trim().isEmpty() && account.length() >= 5 && account.length() <= 50;
    }

    /**
     * Validate dates
     */
    public static boolean isValidDateRange(LocalDate startDate, LocalDate endDate) {
        return startDate != null && endDate != null && !startDate.isAfter(endDate) && !startDate.isBefore(LocalDate.now());
    }

    /**
     * Validate currency
     */
    public static boolean isValidCurrency(String currency) {
        return currency != null && (currency.equals("TND") || currency.equals("EUR") || currency.equals("USD"));
    }

    /**
     * Validate email
     */
    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email).matches();
    }

    /**
     * Validate phone number
     */
    public static boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone).matches();
    }

    /**
     * Validate OTP (6 digits)
     */
    public static boolean isValidOTP(String otp) {
        return otp != null && otp.matches("^[0-9]{6}$");
    }

    /**
     * Validate entire check object
     */
    public static String validateCheck(String checkNumber, double amount, String currency,
                                       LocalDate emissionDate, LocalDate echeanceDate,
                                       String beneficiaryName, String beneficiaryAccount) {
        if (!isValidCheckNumber(checkNumber)) {
            return "Numéro de chèque invalide";
        }
        if (!isValidAmount(amount)) {
            return "Le montant doit être compris entre 0 et 1000000";
        }
        if (!isValidCurrency(currency)) {
            return "Devise invalide (doit être TND, EUR ou USD)";
        }
        if (!isValidDateRange(emissionDate, echeanceDate)) {
            return "Date de début > date de fin ou date début antérieure à ajd";
        }
        if (!isValidBeneficiaryName(beneficiaryName)) {
            return "Nom du bénéficiaire invalide";
        }
        if (!isValidAccountNumber(beneficiaryAccount)) {
            return "Numéro de compte invalide";
        }
        return null; // null means valid
    }

    /**
     * Get validation error message if invalid, null if valid
     */
    public static String getValidationError(String checkNumber, double amount, String currency,
                                            LocalDate emissionDate, LocalDate echeanceDate,
                                            String beneficiaryName, String beneficiaryAccount) {
        return validateCheck(checkNumber, amount, currency, emissionDate, echeanceDate, beneficiaryName, beneficiaryAccount);
    }
}
