package com.espritwallet.model;

import java.math.BigDecimal;

/**
 * Card model – represents a row in the 'cards' table. (Transactions module)
 */
public class Card {

    private Long id;
    private Long userId;
    private String cardNumber;
    private String cardType;
    private String status;
    private String secretCode;
    private String expiryDisplay;
    private BigDecimal limitAmount;
    private BigDecimal balance;
    private String label;

    public Card() {}

    public Card(Long id, Long userId, String cardNumber, String cardType,
                String status, String secretCode, String expiryDisplay,
                BigDecimal limitAmount, BigDecimal balance, String label) {
        this.id = id;
        this.userId = userId;
        this.cardNumber = cardNumber;
        this.cardType = cardType;
        this.status = status;
        this.secretCode = secretCode;
        this.expiryDisplay = expiryDisplay;
        this.limitAmount = limitAmount;
        this.balance = balance;
        this.label = label;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getCardNumber() { return cardNumber; }
    public void setCardNumber(String cardNumber) { this.cardNumber = cardNumber; }

    public String getCardType() { return cardType; }
    public void setCardType(String cardType) { this.cardType = cardType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getSecretCode() { return secretCode; }
    public void setSecretCode(String secretCode) { this.secretCode = secretCode; }

    public String getExpiryDisplay() { return expiryDisplay; }
    public void setExpiryDisplay(String expiryDisplay) { this.expiryDisplay = expiryDisplay; }

    public BigDecimal getLimitAmount() { return limitAmount; }
    public void setLimitAmount(BigDecimal limitAmount) { this.limitAmount = limitAmount; }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    @Override
    public String toString() {
        String lbl = (label != null && !label.isEmpty()) ? label : "Carte";
        return lbl + " - ..." + (cardNumber != null ? cardNumber.substring(Math.max(0, cardNumber.length() - 4)) : "");
    }
}
