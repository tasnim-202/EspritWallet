package com.espritwallet.service;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

/**
 * ScannerService – Mock implementation for OCR and IBAN validation.
 * Created to resolve compilation errors in SmartScannerController.
 */
public class ScannerService {

    /**
     * Extracts data from a cheque image using mock logic.
     * 
     * @param selectedFile The image file to process.
     * @return A map containing extracted amount, iban, and date.
     */
    public Map<String, String> extractChequeData(File selectedFile) {
        Map<String, String> results = new HashMap<>();
        // Mocking extraction results
        results.put("amount", "1234.56");
        results.put("iban", "TN59123456789012345678");
        results.put("date", "2026-06-01");
        return results;
    }

    /**
     * Validates an IBAN and returns bank details.
     * 
     * @param iban The IBAN to validate.
     * @return A map containing validity info and bank details.
     */
    public Map<String, String> validateIban(String iban) {
        Map<String, String> details = new HashMap<>();
        if (iban != null && iban.startsWith("TN")) {
            details.put("valid", "true");
            details.put("bank_name", "Mock Bank - Esprit Wallet");
            // No logo_url provided in mock
        } else {
            details.put("valid", "false");
            details.put("bank_name", "Unknown Bank");
        }
        return details;
    }
}
