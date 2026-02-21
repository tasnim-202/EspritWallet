package com.espritwallet.service;

import com.espritwallet.dao.AccountDAO;
import com.espritwallet.dao.DigitalChequeDAO;
import com.espritwallet.model.DigitalCheque;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public class DigitalChequeService {

    public enum RedemptionResult {
        SUCCESS, NOT_FOUND, EXPIRED, ALREADY_REDEEMED, WRONG_TOKEN, BLOCKED, INSUFFICIENT_FUNDS, UNAUTHORIZED, PENDING_BANK_OK, ERROR
    }

    private final DigitalChequeDAO dao = new DigitalChequeDAO();
    private final AccountDAO accountDAO = new AccountDAO();

    /**
     * Issue a new digital cheque
     */
    public boolean issueCheque(int senderId, double amount, LocalDate expiry, String receiverIban) {
        // Soft balance check
        BigDecimal balance = accountDAO.getTotalBalance(senderId);
        if (balance.doubleValue() < amount) return false;

        DigitalCheque dc = new DigitalCheque();
        dc.setSenderId(senderId);
        dc.setAmount(amount);
        dc.setExpirationDate(expiry);
        dc.setReceiverIban(receiverIban);
        dc.setChequeNumber("DIG-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        
        // Secure Token Generation (Simple random for now, can use SecureRandom)
        String token = UUID.randomUUID().toString().substring(0, 10).toUpperCase();
        dc.setSecureToken(token);
        
        return dao.create(dc);
    }

    /**
     * Main Redemption Algorithm
     */
    public RedemptionResult redeem(String chequeNumber, String token, Integer currentUserId, String targetIban) {
        DigitalCheque dc = dao.findByNumber(chequeNumber);
        
        // 1. Basic Validations
        if (dc == null) return RedemptionResult.NOT_FOUND;
        if (dc.getStatus() == DigitalCheque.Status.CANCELLED) return RedemptionResult.BLOCKED;
        if (dc.getStatus() == DigitalCheque.Status.REDEEMED) return RedemptionResult.ALREADY_REDEEMED;
        if (dc.getExpirationDate().isBefore(LocalDate.now())) {
            dc.setStatus(DigitalCheque.Status.EXPIRED);
            dao.update(dc);
            return RedemptionResult.EXPIRED;
        }

        // 2. Token Security & Failure Counter
        if (!dc.getSecureToken().equalsIgnoreCase(token)) {
            dc.setFailedAttempts(dc.getFailedAttempts() + 1);
            dao.logAttempt(dc.getId(), "FAILED_TOKEN", currentUserId, "Wrong token entered: " + token);
            if (dc.getFailedAttempts() >= 3) {
                dc.setStatus(DigitalCheque.Status.CANCELLED);
                dao.logAttempt(dc.getId(), "BLOCKED", null, "Maximum attempts reached. Cheque blocked.");
            }
            dao.update(dc);
            return (dc.getStatus() == DigitalCheque.Status.CANCELLED) ? RedemptionResult.BLOCKED : RedemptionResult.WRONG_TOKEN;
        }

        // 3. Scenario Selection
        
        // A. Wallet-to-Bank (W2B) - If IBAN is provided and not internal
        if (targetIban != null && !targetIban.isEmpty()) {
            dc.setStatus(DigitalCheque.Status.PENDING_BANK);
            dc.setReceiverIban(targetIban);
            dao.update(dc);
            dao.logAttempt(dc.getId(), "REDEEM_BANK_PENDING", currentUserId, "IBAN: " + targetIban);
            return RedemptionResult.PENDING_BANK_OK;
        }

        // B. Wallet-to-Wallet (W2W)
        if (currentUserId != null) {
            // Check if cheque was restricted to a specific user (optional rule)
            if (dc.getReceiverId() != null && !dc.getReceiverId().equals(currentUserId)) {
                return RedemptionResult.UNAUTHORIZED;
            }

            // Perform Atomic Transaction
            boolean success = dao.performW2WRedemption(dc, currentUserId);
            if (success) {
                dao.logAttempt(dc.getId(), "REDEEM_W2W_SUCCESS", currentUserId, "Instantly redeemed to wallet");
                return RedemptionResult.SUCCESS;
            } else {
                return RedemptionResult.INSUFFICIENT_FUNDS;
            }
        }

        return RedemptionResult.ERROR;
    }

    /**
     * Admin Final Approval for Bank Transfer (W2B)
     */
    public boolean approveBankRedemption(int chequeId, int adminId) {
        // This would involve debiting sender then marking redeemed
        // For simplicity, we can reuse logic or create a specific admin flow
        return false; 
    }
}
