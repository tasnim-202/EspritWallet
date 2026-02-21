package com.espritwallet.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Credit model – representing a banking credit request.
 */
public class Credit {
    private int id;
    private int userId;
    private String userName; // For display
    private BigDecimal amount;
    private BigDecimal interestRate;
    private int durationMonths;
    private BigDecimal monthlyPayment;
    private BigDecimal totalAmount;
    private Status status;
    private LocalDateTime requestDate;
    private LocalDateTime approvalDate;

    public enum Status {
        PENDING, APPROVED, REJECTED, COMPLETED
    }

    public Credit() {}

    public Credit(int id, int userId, BigDecimal amount, BigDecimal interestRate, int durationMonths, 
                  BigDecimal monthlyPayment, BigDecimal totalAmount, Status status, 
                  LocalDateTime requestDate, LocalDateTime approvalDate) {
        this.id = id;
        this.userId = userId;
        this.amount = amount;
        this.interestRate = interestRate;
        this.durationMonths = durationMonths;
        this.monthlyPayment = monthlyPayment;
        this.totalAmount = totalAmount;
        this.status = status;
        this.requestDate = requestDate;
        this.approvalDate = approvalDate;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public BigDecimal getInterestRate() { return interestRate; }
    public void setInterestRate(BigDecimal interestRate) { this.interestRate = interestRate; }

    public int getDurationMonths() { return durationMonths; }
    public void setDurationMonths(int durationMonths) { this.durationMonths = durationMonths; }

    // --- Aliases for backward compatibility ---
    public double getMontant() { return amount != null ? amount.doubleValue() : 0; }
    public double getTauxInteret() { return interestRate != null ? interestRate.doubleValue() : 0; }
    public int getDuree() { return durationMonths; }

    public BigDecimal getMonthlyPayment() { return monthlyPayment; }
    public void setMonthlyPayment(BigDecimal monthlyPayment) { this.monthlyPayment = monthlyPayment; }

    public BigDecimal getTotalAmount() { return totalAmount; }
    public void setTotalAmount(BigDecimal totalAmount) { this.totalAmount = totalAmount; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public LocalDateTime getRequestDate() { return requestDate; }
    public void setRequestDate(LocalDateTime requestDate) { this.requestDate = requestDate; }

    public LocalDateTime getApprovalDate() { return approvalDate; }
    public void setApprovalDate(LocalDateTime approvalDate) { this.approvalDate = approvalDate; }

    // --- Static Utility for backward compatibility ---
    public static double calculerMensualite(double montant, double tauxPct, int dureeMois) {
        if (dureeMois <= 0) return 0;
        double total = calculerTotal(montant, tauxPct, dureeMois);
        return total / dureeMois;
    }

    public static double calculerTotal(double montant, double tauxPct, int dureeMois) {
        // Total = Amount + (Amount * InterestRate * Duration / 12)
        double interest = montant * (tauxPct / 100.0) * (dureeMois / 12.0);
        return montant + interest;
    }
}
