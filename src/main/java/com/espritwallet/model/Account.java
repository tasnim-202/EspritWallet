package com.espritwallet.model;

import java.math.BigDecimal;

/**
 * Account model – represents a row in the 'accounts' table.
 */
public class Account {

    private int id;
    private String accountNumber;
    private BigDecimal balance;
    private String accountType;
    private String status;
    private int userId;

    public Account() {}

    public Account(String accountNumber, BigDecimal balance, String accountType,
                   String status, int userId) {
        this.accountNumber = accountNumber;
        this.balance = balance;
        this.accountType = accountType;
        this.status = status;
        this.userId = userId;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getAccountNumber() { return accountNumber; }
    public void setAccountNumber(String accountNumber) { this.accountNumber = accountNumber; }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }

    public String getAccountType() { return accountType; }
    public void setAccountType(String accountType) { this.accountType = accountType; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    @Override
    public String toString() {
        return "Account{id=" + id + ", number='" + accountNumber
                + "', type='" + accountType + "', balance=" + balance + "}";
    }
}
