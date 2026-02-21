package com.espritwallet.model;

public class Bank {
    private int id;
    private String bankName;
    private String bankCode;
    private String swiftCode;

    public Bank() {}

    public Bank(int id, String bankName, String bankCode, String swiftCode) {
        this.id = id;
        this.bankName = bankName;
        this.bankCode = bankCode;
        this.swiftCode = swiftCode;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }

    public String getBankCode() { return bankCode; }
    public void setBankCode(String bankCode) { this.bankCode = bankCode; }

    public String getSwiftCode() { return swiftCode; }
    public void setSwiftCode(String swiftCode) { this.swiftCode = swiftCode; }
}
