package com.espritwallet.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class DigitalCheque {
    public enum Status {
        ISSUED, REDEEMED, EXPIRED, CANCELLED, PENDING_BANK
    }

    private int id;
    private String chequeNumber;
    private int senderId;
    private Integer receiverId;    // Null for W2B or "open" cheques
    private String receiverIban;  // For W2B
    private double amount;
    private String secureToken;
    private Status status;
    private LocalDate expirationDate;
    private int failedAttempts;
    private LocalDateTime createdAt;
    private LocalDateTime redeemedAt;

    public DigitalCheque() {
        this.status = Status.ISSUED;
        this.failedAttempts = 0;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getChequeNumber() { return chequeNumber; }
    public void setChequeNumber(String chequeNumber) { this.chequeNumber = chequeNumber; }

    public int getSenderId() { return senderId; }
    public void setSenderId(int senderId) { this.senderId = senderId; }

    public Integer getReceiverId() { return receiverId; }
    public void setReceiverId(Integer receiverId) { this.receiverId = receiverId; }

    public String getReceiverIban() { return receiverIban; }
    public void setReceiverIban(String receiverIban) { this.receiverIban = receiverIban; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getSecureToken() { return secureToken; }
    public void setSecureToken(String secureToken) { this.secureToken = secureToken; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public LocalDate getExpirationDate() { return expirationDate; }
    public void setExpirationDate(LocalDate expirationDate) { this.expirationDate = expirationDate; }

    public int getFailedAttempts() { return failedAttempts; }
    public void setFailedAttempts(int failedAttempts) { this.failedAttempts = failedAttempts; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getRedeemedAt() { return redeemedAt; }
    public void setRedeemedAt(LocalDateTime redeemedAt) { this.redeemedAt = redeemedAt; }

    @Override
    public String toString() {
        return "DigitalCheque{" +
                "num='" + chequeNumber + '\'' +
                ", amount=" + amount +
                ", status=" + status +
                '}';
    }
}
