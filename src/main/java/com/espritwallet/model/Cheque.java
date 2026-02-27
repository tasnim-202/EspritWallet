package com.espritwallet.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Cheque {
    public enum Status {
        PENDING, VALIDATED, REJECTED, CANCELLED, EXPIRED, REDEEMED
    }

    public enum ClearingStatus {
        INTERNAL, PENDING_CLEARING, CLEARED, FAILED
    }

    private int id;
    private String chequeNumber;
    private int senderId;
    private String receiverIban;
    private int receiverBankId;
    private double amount;
    private LocalDate issueDate;
    private LocalDate expiryDate;
    private Status status = Status.PENDING;
    private ClearingStatus clearingStatus;
    private LocalDateTime validationDate;
    private Integer adminId; // Nullable
    private String clearingReference;
    private String description;
    private String secureToken;
    private int failedAttempts;
    private LocalDateTime createdAt;

    public Cheque() {}

    public Cheque(String chequeNumber, int senderId, String receiverIban, int receiverBankId, double amount, LocalDate issueDate, LocalDate expiryDate) {
        this.chequeNumber = chequeNumber;
        this.senderId = senderId;
        this.receiverIban = receiverIban;
        this.receiverBankId = receiverBankId;
        this.amount = amount;
        this.issueDate = issueDate;
        this.expiryDate = expiryDate;
        this.status = Status.PENDING;
        this.clearingStatus = ClearingStatus.INTERNAL;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getChequeNumber() { return chequeNumber; }
    public void setChequeNumber(String chequeNumber) { this.chequeNumber = chequeNumber; }

    public int getSenderId() { return senderId; }
    public void setSenderId(int senderId) { this.senderId = senderId; }

    public String getReceiverIban() { return receiverIban; }
    public void setReceiverIban(String receiverIban) { this.receiverIban = receiverIban; }

    public int getReceiverBankId() { return receiverBankId; }
    public void setReceiverBankId(int receiverBankId) { this.receiverBankId = receiverBankId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public LocalDate getIssueDate() { return issueDate; }
    public void setIssueDate(LocalDate issueDate) { this.issueDate = issueDate; }

    public LocalDate getExpiryDate() { return expiryDate; }
    public void setExpiryDate(LocalDate expiryDate) { this.expiryDate = expiryDate; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public ClearingStatus getClearingStatus() { return clearingStatus; }
    public void setClearingStatus(ClearingStatus clearingStatus) { this.clearingStatus = clearingStatus; }

    public LocalDateTime getValidationDate() { return validationDate; }
    public void setValidationDate(LocalDateTime validationDate) { this.validationDate = validationDate; }

    public Integer getAdminId() { return adminId; }
    public void setAdminId(Integer adminId) { this.adminId = adminId; }

    public String getClearingReference() { return clearingReference; }
    public void setClearingReference(String clearingReference) { this.clearingReference = clearingReference; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getSecureToken() { return secureToken; }
    public void setSecureToken(String secureToken) { this.secureToken = secureToken; }

    public int getFailedAttempts() { return failedAttempts; }
    public void setFailedAttempts(int failedAttempts) { this.failedAttempts = failedAttempts; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
