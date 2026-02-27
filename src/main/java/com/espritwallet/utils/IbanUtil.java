package com.espritwallet.utils;

import java.util.Random;

/**
 * Utility to generate valid-looking Tunisian IBANs.
 * Format: TN59 [BankCode 5] [BranchCode 5] [AccountNumber 12] [Key 2]
 * For Esprit Bank: BankCode=00100, BranchCode=00001
 */
public class IbanUtil {

    private static final String COUNTRY_CODE = "TN59";
    private static final String BANK_CODE = "01";       // 2 digits
    private static final String BRANCH_CODE = "001";    // 3 digits
    private static final Random RANDOM = new Random();

    public static String generateIban() {
        // Generate 13 random digits for account number
        StringBuilder accountNumber = new StringBuilder();
        for (int i = 0; i < 13; i++) {
            accountNumber.append(RANDOM.nextInt(10));
        }
        
        // Construct core part (Bank + Branch + Account) = 18 digits
        String core = BANK_CODE + BRANCH_CODE + accountNumber.toString();
        
        // Calculate 2Key digits (simplified modulus 97)
        // Tunisian RIB key = 97 - ( (Bank*10^18 + Branch*10^15 + Account*10^2) % 97 )
        // For simplicity and uniqueness, we'll just generate 2 random digits or use a simple mod.
        int key = RANDOM.nextInt(90) + 10; // 2 digits (10-99)
        
        return COUNTRY_CODE + core + key;
    }
}
