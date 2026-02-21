package com.espritwallet.utils;

import com.espritwallet.model.ChequeNumerique;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class DigitalSignatureUtil {
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /**
     * Generate digital signature for a check
     * Signature = SHA-256(userId + montant + beneficiaireCompte + timestamp)
     */
    public static String generateSignature(int emetteurId, double montant, String beneficiaireCompte) {
        LocalDateTime timestamp = LocalDateTime.now();
        String data = emetteurId + "|" + montant + "|" + beneficiaireCompte + "|" + timestamp.format(formatter);
        return EncryptionUtil.hashSHA256(data);
    }

    /**
     * Generate signature with custom timestamp (for reproducible signatures)
     */
    public static String generateSignatureWithTimestamp(int emetteurId, double montant, 
                                                       String beneficiaireCompte, LocalDateTime timestamp) {
        String data = emetteurId + "|" + montant + "|" + beneficiaireCompte + "|" + timestamp.format(formatter);
        return EncryptionUtil.hashSHA256(data);
    }

    /**
     * Generate full signature for a cheque with all details
     */
    public static String generateFullSignature(ChequeNumerique cheque) {
        String data = cheque.getEmetteurId() + "|" +
                     cheque.getNumeroCheque() + "|" +
                     cheque.getMontant() + "|" +
                     cheque.getDevise() + "|" +
                     cheque.getBeneficiaireCompte() + "|" +
                     cheque.getBeneficiairenom() + "|" +
                     cheque.getDateEmission() + "|" +
                     cheque.getDateEcheance() + "|" +
                     LocalDateTime.now().format(formatter);
        return EncryptionUtil.hashSHA256(data);
    }

    /**
     * Verify signature (check if the signature matches the data)
     */
    public static boolean verifySignature(String signature, int emetteurId, double montant, String beneficiaireCompte) {
        String recalculatedSignature = generateSignature(emetteurId, montant, beneficiaireCompte);
        return signature.equals(recalculatedSignature);
    }

    /**
     * Generate a truncated signature for display (first 16 characters)
     */
    public static String getTruncatedSignature(String fullSignature) {
        if (fullSignature != null && fullSignature.length() >= 16) {
            return fullSignature.substring(0, 16) + "...";
        }
        return fullSignature;
    }

    /**
     * Create a checksum for quick verification
     */
    public static String generateChecksum(ChequeNumerique cheque) {
        String data = cheque.getNumeroCheque() + cheque.getMontant() + cheque.getBeneficiaireCompte();
        return EncryptionUtil.hashMD5(data);
    }

    /**
     * Verify checksum
     */
    public static boolean verifyChecksum(ChequeNumerique cheque, String checksum) {
        return generateChecksum(cheque).equals(checksum);
    }
}
