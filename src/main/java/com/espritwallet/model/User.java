package com.espritwallet.model;

import java.time.LocalDateTime;

/**
 * User model – represents a row in the 'users' table.
 * Supports roles (USER/ADMIN), email verification, 2FA, and credit eligibility (revenu).
 */
public class User {

    private int id;
    private String firstName;
    private String lastName;
    private String email;
    private String passwordHash;
    private String phone;
    private String role;              // "USER" or "ADMIN"
    private String profileImage;
    private boolean emailVerified;
    private boolean twoFactorEnabled;
    private String accountStatus;     // "ACTIVE" or "SUSPENDED"
    private double revenu;            // Monthly income (for credit eligibility)
    private int bankId;
    private String iban;
    private double balance;
    private LocalDateTime createdAt;

    // ── Constructors ────────────────────────────────────────

    public User() {}

    public User(String firstName, String lastName, String email, String passwordHash,
                String phone, String role) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.phone = phone;
        this.role = role;
        this.emailVerified = false;
        this.twoFactorEnabled = false;
        this.accountStatus = "ACTIVE";
        this.revenu = 0;
        this.balance = 0;
    }

    // ── Getters & Setters ───────────────────────────────────

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

    public String getFullName() {
        return (firstName != null ? firstName : "") + " " + (lastName != null ? lastName : "");
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getProfileImage() { return profileImage; }
    public void setProfileImage(String profileImage) { this.profileImage = profileImage; }

    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }

    public boolean isTwoFactorEnabled() { return twoFactorEnabled; }
    public void setTwoFactorEnabled(boolean twoFactorEnabled) { this.twoFactorEnabled = twoFactorEnabled; }

    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }

    public double getRevenu() { return revenu; }
    public void setRevenu(double revenu) { this.revenu = revenu; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public int getBankId() { return bankId; }
    public void setBankId(int bankId) { this.bankId = bankId; }

    public String getIban() { return iban; }
    public void setIban(String iban) { this.iban = iban; }

    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }

    public boolean isAdmin() { return "ADMIN".equals(role); }

    /**
     * Credit eligibility analysis: monthly payment must not exceed 40% of income.
     */
    public boolean analyserDossier(double montantSouhaite, double tauxInteret, int dureeMois) {
        double mensualite = Credit.calculerMensualite(montantSouhaite, tauxInteret, dureeMois);
        return mensualite <= revenu * 0.40;
    }

    @Override
    public String toString() {
        return "User{id=" + id + ", name='" + getFullName() + "', email='" + email
                + "', role='" + role + "'}";
    }
}
