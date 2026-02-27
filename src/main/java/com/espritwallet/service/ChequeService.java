package com.espritwallet.service;

import com.espritwallet.dao.AccountDAO;
import com.espritwallet.dao.ChequeDAO;
import com.espritwallet.dao.UserDAO;
import com.espritwallet.model.Cheque;
import com.espritwallet.model.User;
import com.espritwallet.utils.SessionManager;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * ChequeService — Business logic for cheque operations.
 *
 * ─── LIFECYCLE (PENDING-FIRST) ───────────────────────────────────────────────
 *
 *   User submits form  →  createCheque()
 *      • Balance check only (do NOT deduct yet)
 *      • Store in DB with status = PENDING
 *      • No money movement at all
 *
 *   Admin validates    →  validateCheque()
 *      • Deduct from sender   ← money moves HERE
 *      • Credit the receiver
 *      • status → VALIDATED
 *
 *   Admin rejects      →  rejectCheque()
 *      • No money was moved, so no refund needed
 *      • status → REJECTED
 *
 *   User cancels while PENDING → cancelCheque()
 *      • No money was moved, so no refund needed
 *      • status → CANCELLED
 *
 *   User hard-deletes while PENDING → softDeleteCheque()
 *      • No money was moved, so no refund needed
 *      • Soft-delete record
 *
 * ─────────────────────────────────────────────────────────────────────────────
 */
public class ChequeService {

    private final ChequeDAO    chequeDAO    = new ChequeDAO();
    private final UserDAO      userDAO      = new UserDAO();
    private final AccountDAO   accountDAO   = new AccountDAO();
    private final ClearingService clearingService = new ClearingService();

    // ══════════════════════════════════ CREATE ══════════════════════════════════

    /**
     * Submit a new cheque — stores it in PENDING state.
     *
     * IMPORTANT:  No balance is deducted here.
     * The balance check is a "soft reservation" guard only.
     * The actual deduction happens only when the admin VALIDATES the cheque.
     */
    public boolean createCheque(Cheque cheque) {
        try {
            // ── 1.  Balance guard (reservation check only — no deduction) ────────
            BigDecimal totalBalance = accountDAO.getTotalBalance(cheque.getSenderId());
            if (totalBalance.doubleValue() < cheque.getAmount()) {
                System.err.println("[ChequeService] Insufficient balance. Have: "
                        + totalBalance + "  Need: " + cheque.getAmount());
                return false;
            }

            // ── 2.  Auto-generate cheque number if missing ────────────────────────
            if (cheque.getChequeNumber() == null || cheque.getChequeNumber().isEmpty()) {
                cheque.setChequeNumber("CHQ-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
            }

            // ── 3.  Detect internal vs. interbank transfer ────────────────────────
            User internalReceiver = userDAO.findByIban(cheque.getReceiverIban());
            if (internalReceiver != null) {
                cheque.setClearingStatus(Cheque.ClearingStatus.INTERNAL);
                cheque.setReceiverBankId(internalReceiver.getBankId());
            } else {
                cheque.setClearingStatus(Cheque.ClearingStatus.PENDING_CLEARING);
            }

            // ── 4.  Generate secure token for redemption ──────────────────────
            String token = UUID.randomUUID().toString().replace("-", "").substring(0, 10).toUpperCase();
            cheque.setSecureToken(token);

            // ── 5.  Force status to PENDING regardless of what the caller set ─────
            cheque.setStatus(Cheque.Status.PENDING);

            // ── 6.  Persist — NO money movement ───────────────────────────────────
            boolean created = chequeDAO.create(cheque);
            if (created) {
                System.out.println("[ChequeService] Cheque created (PENDING, awaiting admin validation): "
                        + cheque.getChequeNumber() + " | Token: " + token);
            }
            return created;

        } catch (Exception e) {
            System.err.println("[ChequeService] Critical error during creation: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    // ══════════════════════════════════ READ ══════════════════════════════════

    public List<Cheque> getSentCheques(int userId) {
        return chequeDAO.findBySender(userId);
    }

    public List<Cheque> getReceivedCheques(String iban) {
        return chequeDAO.findByReceiverIban(iban);
    }

    public List<Cheque> getAllCheques() {
        return chequeDAO.findAll();
    }

    public Cheque getChequeById(int id) {
        return chequeDAO.findById(id);
    }

    public List<Cheque> getChequesByDateRange(LocalDate from, LocalDate to) {
        return chequeDAO.findByDateRange(from, to);
    }

    // ══════════════════════════════════ ADMIN ACTIONS ══════════════════════════════════

    /**
     * Admin validates a PENDING cheque.
     *
     * This is the single point where money moves:
     *   → Deduct amount from sender
     *   → Credit amount to receiver (if internal or cleared)
     */
    public boolean validateCheque(int chequeId, int adminId) {
        Cheque cheque = chequeDAO.findById(chequeId);
        if (cheque == null) {
            System.err.println("[ChequeService] validateCheque: cheque not found id=" + chequeId);
            return false;
        }
        if (cheque.getStatus() != Cheque.Status.PENDING) {
            System.err.println("[ChequeService] validateCheque: cheque not PENDING, status=" + cheque.getStatus());
            return false;
        }

        // ── Final balance guard before deducting ─────────────────────────────
        BigDecimal senderBalance = accountDAO.getTotalBalance(cheque.getSenderId());
        if (senderBalance.doubleValue() < cheque.getAmount()) {
            System.err.println("[ChequeService] validateCheque: sender no longer has sufficient balance. "
                    + "Have: " + senderBalance + "  Need: " + cheque.getAmount());
            return false;
        }

        // ── Update cheque record ──────────────────────────────────────────────
        cheque.setStatus(Cheque.Status.VALIDATED);
        cheque.setAdminId(adminId);
        cheque.setValidationDate(LocalDateTime.now());
        if (!chequeDAO.update(cheque)) {
            System.err.println("[ChequeService] validateCheque: DB update failed.");
            return false;
        }

        // ── Deduct from sender (money leaves sender NOW) ──────────────────────
        accountDAO.deductBalance(cheque.getSenderId(), BigDecimal.valueOf(cheque.getAmount()));
        User sender = userDAO.findById(cheque.getSenderId());
        if (sender != null) {
            sender.setBalance(sender.getBalance() - cheque.getAmount());
            userDAO.updateProfile(sender);
        }

        // ── Credit receiver (internal or interbank-cleared) ───────────────────
        if (cheque.getClearingStatus() == Cheque.ClearingStatus.INTERNAL
                || cheque.getClearingStatus() == Cheque.ClearingStatus.CLEARED) {
            User receiver = userDAO.findByIban(cheque.getReceiverIban());
            if (receiver != null) {
                accountDAO.addBalance(receiver.getId(), BigDecimal.valueOf(cheque.getAmount()));
                receiver.setBalance(receiver.getBalance() + cheque.getAmount());
                userDAO.updateProfile(receiver);
            }
        }

        System.out.println("[ChequeService] Cheque VALIDATED. "
                + cheque.getChequeNumber() + " → " + cheque.getAmount() + " TND moved.");
        return true;
    }

    /**
     * Admin rejects a PENDING cheque.
     * No money was ever deducted, so no refund is needed.
     */
    public boolean rejectCheque(int chequeId, int adminId) {
        Cheque cheque = chequeDAO.findById(chequeId);
        if (cheque == null || cheque.getStatus() != Cheque.Status.PENDING) return false;

        // No money movement — simply mark as REJECTED
        cheque.setStatus(Cheque.Status.REJECTED);
        cheque.setAdminId(adminId);
        cheque.setValidationDate(LocalDateTime.now());

        System.out.println("[ChequeService] Cheque REJECTED (no money movement): " + cheque.getChequeNumber());
        return chequeDAO.update(cheque);
    }

    // ══════════════════════════════════ USER ACTIONS ══════════════════════════════════

    /**
     * User cancels their own PENDING cheque.
     * No money was ever deducted, so no refund is needed.
     */
    public boolean cancelCheque(int chequeId, int userId) {
        Cheque cheque = chequeDAO.findById(chequeId);
        if (cheque == null || cheque.getStatus() != Cheque.Status.PENDING) return false;
        if (cheque.getSenderId() != userId) return false;

        // No refund needed — money was never deducted
        cheque.setStatus(Cheque.Status.CANCELLED);
        System.out.println("[ChequeService] Cheque CANCELLED by user (no money movement): " + cheque.getChequeNumber());
        return chequeDAO.update(cheque);
    }

    /**
     * User soft-deletes their own PENDING cheque.
     * No money was ever deducted, so no refund is needed.
     */
    public boolean softDeleteCheque(int chequeId, int userId) {
        Cheque cheque = chequeDAO.findById(chequeId);
        if (cheque == null || cheque.getStatus() != Cheque.Status.PENDING) return false;
        if (cheque.getSenderId() != userId) return false;

        // No refund needed — money was never deducted
        System.out.println("[ChequeService] Cheque soft-deleted by user (no money movement): " + cheque.getChequeNumber());
        return chequeDAO.softDelete(chequeId);
    }

    /** User can edit the expiry date of their PENDING cheque */
    public boolean editExpiryDate(int chequeId, int userId, LocalDate newDate) {
        Cheque cheque = chequeDAO.findById(chequeId);
        if (cheque == null || cheque.getStatus() != Cheque.Status.PENDING) return false;
        if (cheque.getSenderId() != userId) return false;
        if (newDate.isBefore(cheque.getIssueDate()) || newDate.isBefore(LocalDate.now())) return false;
        return chequeDAO.updateExpiryDate(chequeId, newDate);
    }

    // ══════════════════════════════════ CLEARING ACTIONS (admin) ══════════════════════════════════

    /**
     * Approve interbank clearing for a cheque.
     * Sets clearing_status → CLEARED (still awaiting admin final validation).
     */
    public boolean approveClearing(int chequeId, int adminId) {
        Cheque cheque = chequeDAO.findById(chequeId);
        if (cheque == null) return false;
        if (cheque.getClearingStatus() != Cheque.ClearingStatus.PENDING_CLEARING) return false;

        cheque.setClearingStatus(Cheque.ClearingStatus.CLEARED);
        cheque.setClearingReference("CLR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        cheque.setAdminId(adminId);
        return chequeDAO.update(cheque);
    }

    /**
     * Mark clearing as FAILED.
     * No money was deducted (cheque was still PENDING),
     * so no refund is necessary.
     */
    public boolean markClearingFailed(int chequeId, int adminId) {
        Cheque cheque = chequeDAO.findById(chequeId);
        if (cheque == null) return false;
        if (cheque.getClearingStatus() != Cheque.ClearingStatus.PENDING_CLEARING) return false;

        cheque.setClearingStatus(Cheque.ClearingStatus.FAILED);
        cheque.setAdminId(adminId);
        // No refund — money was never deducted in the pending-first model
        System.out.println("[ChequeService] Clearing FAILED (no refund needed in pending-first model): "
                + cheque.getChequeNumber());
        return chequeDAO.update(cheque);
    }

    // ══════════════════════════════════ DELETE ══════════════════════════════════

    public boolean deleteRejectedCheque(int chequeId) {
        return chequeDAO.deleteRejected(chequeId);
    }

    public boolean updateCheque(Cheque cheque) {
        return chequeDAO.fullUpdate(cheque);
    }

    // ══════════════════════════════════ REDEMPTION ALGORITHM ══════════════════════════════════

    /**
     * ═══════════════════════════════════════════════════════════════
     *  DIGITAL CHEQUE REDEMPTION ALGORITHM
     * ═══════════════════════════════════════════════════════════════
     *
     *  RULES:
     *   1. The cheque must exist and be in VALIDATED status.
     *   2. The cheque must NOT be expired (expiryDate >= today).
     *   3. The caller's IBAN must match the cheque's receiver_iban.
     *   4. Mark the cheque as REDEEMED (idempotency guard via SQL WHERE).
     *   5. Credit the receiver's account.
     *   6. Update receiver's user-profile balance for UI sync.
     *
     *  SECURITY:
     *   - Idempotency: the DB UPDATE only succeeds if status = VALIDATED,
     *     so double-redemption is impossible even under race conditions.
     *   - Ownership check: receiver IBAN must belong to the authenticated user.
     *
     *  NOTE: In the pending-first model, sender's balance was already deducted
     *  at validation time, so redemption only credits the receiver.
     */
    public RedemptionResult redeemCheque(String chequeNumber, String secureToken, int receiverUserId) {
        try {
            Cheque cheque = chequeDAO.findAll().stream()
                    .filter(c -> chequeNumber.equalsIgnoreCase(c.getChequeNumber()))
                    .findFirst()
                    .orElse(null);

            if (cheque == null) return RedemptionResult.NOT_FOUND;
            if (cheque.getStatus() == Cheque.Status.CANCELLED) return RedemptionResult.BLOCKED;
            if (cheque.getStatus() == Cheque.Status.REDEEMED) return RedemptionResult.ALREADY_REDEEMED;
            if (cheque.getStatus() != Cheque.Status.VALIDATED) return RedemptionResult.INVALID_STATUS;

            if (cheque.getExpiryDate() != null && LocalDate.now().isAfter(cheque.getExpiryDate())) {
                cheque.setStatus(Cheque.Status.EXPIRED);
                chequeDAO.update(cheque);
                return RedemptionResult.EXPIRED;
            }

            // ── Secure Token Validation ──────────────────────────────────────
            if (cheque.getSecureToken() != null && !cheque.getSecureToken().isEmpty()) {
                if (secureToken == null || !cheque.getSecureToken().equalsIgnoreCase(secureToken)) {
                    chequeDAO.incrementFailedAttempts(cheque.getId());
                    int attempts = cheque.getFailedAttempts() + 1;
                    System.out.println("[Redemption] Wrong token for " + chequeNumber
                            + " — attempt " + attempts + "/3");
                    if (attempts >= 3) {
                        chequeDAO.blockCheque(cheque.getId());
                        System.out.println("[Redemption] BLOCKED — " + chequeNumber + " after 3 failed attempts.");
                        return RedemptionResult.BLOCKED;
                    }
                    return RedemptionResult.WRONG_TOKEN;
                }
            }

            // ── Ownership check ──────────────────────────────────────────────
            User receiver = userDAO.findById(receiverUserId);
            if (receiver == null) return RedemptionResult.UNAUTHORIZED;
            if (receiver.getIban() == null
                    || !receiver.getIban().equalsIgnoreCase(cheque.getReceiverIban())) {
                return RedemptionResult.UNAUTHORIZED;
            }

            // Atomic mark — guards against double-spend
            boolean marked = chequeDAO.markRedeemed(cheque.getId());
            if (!marked) return RedemptionResult.ALREADY_REDEEMED;

            // Credit receiver
            accountDAO.addBalance(receiverUserId, BigDecimal.valueOf(cheque.getAmount()));
            receiver.setBalance(receiver.getBalance() + cheque.getAmount());
            userDAO.updateProfile(receiver);

            System.out.println("[Redemption] SUCCESS – " + chequeNumber
                    + " redeemed for " + cheque.getAmount() + " TND by user " + receiverUserId);
            return RedemptionResult.SUCCESS;

        } catch (Exception e) {
            System.err.println("[Redemption] Critical error: " + e.getMessage());
            e.printStackTrace();
            return RedemptionResult.ERROR;
        }
    }

    /** Result codes for the redemption algorithm */
    public enum RedemptionResult {
        SUCCESS, NOT_FOUND, INVALID_STATUS, EXPIRED, UNAUTHORIZED, ALREADY_REDEEMED, WRONG_TOKEN, BLOCKED, ERROR;

        public String toMessage() {
            return switch (this) {
                case SUCCESS          -> "✅ Chèque encaissé avec succès !";
                case NOT_FOUND        -> "❌ Numéro de chèque introuvable.";
                case INVALID_STATUS   -> "⚠️ Ce chèque n'est pas dans un état encaissable (doit être VALIDÉ).";
                case EXPIRED          -> "⏰ Ce chèque est expiré et a été marqué automatiquement.";
                case UNAUTHORIZED     -> "🔒 Votre IBAN ne correspond pas au bénéficiaire de ce chèque.";
                case ALREADY_REDEEMED -> "⚠️ Ce chèque a déjà été encaissé.";
                case WRONG_TOKEN      -> "🔐 Code de sécurité incorrect. Vérifiez auprès de l'émetteur.";
                case BLOCKED          -> "🚫 Chèque bloqué après 3 tentatives erronées. Contactez le support.";
                case ERROR            -> "❌ Erreur système lors de l'encaissement. Réessayez.";
            };
        }
    }
}
