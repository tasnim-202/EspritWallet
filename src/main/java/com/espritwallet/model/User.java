package com.espritwallet.model;

public class User {
    private int id;
    private String firstName;
    private String lastName;
    private String email;
    private String passwordHash;
    private String phone;
    private String role;
    private String profileImage;
    private String accountStatus = "ACTIVE";
    private boolean emailVerified = false;
    private boolean twoFactorEnabled = false;
    private String faceModelPath; // Added for 2FA

    // Restored fields for project compatibility
    private String iban;
    private Integer bankId;
    private double balance = 0.0;
    private double revenu = 0.0;

    public User() {}

    public User(int id, String email, String passwordHash) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
    }

    public User(String firstName, String lastName, String email, String passwordHash, String phone, String role) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.phone = phone;
        this.role = role;
    }

    // New constructor for full restoration
    public User(int id, String firstName, String lastName, String email, String passwordHash, 
                String phone, String role, String profileImage, String accountStatus, 
                boolean emailVerified, boolean twoFactorEnabled, String faceModelPath) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.phone = phone;
        this.role = role;
        this.profileImage = profileImage;
        this.accountStatus = accountStatus;
        this.emailVerified = emailVerified;
        this.twoFactorEnabled = twoFactorEnabled;
        this.faceModelPath = faceModelPath;
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }

    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }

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

    public String getAccountStatus() { return accountStatus; }
    public void setAccountStatus(String accountStatus) { this.accountStatus = accountStatus; }

    public boolean isEmailVerified() { return emailVerified; }
    public void setEmailVerified(boolean emailVerified) { this.emailVerified = emailVerified; }

    public boolean isTwoFactorEnabled() { return twoFactorEnabled; }
    public void setTwoFactorEnabled(boolean twoFactorEnabled) { this.twoFactorEnabled = twoFactorEnabled; }

    public String getFaceModelPath() { return faceModelPath; }
    public void setFaceModelPath(String faceModelPath) { this.faceModelPath = faceModelPath; }

    // Restored getters/setters
    public String getIban() { return iban; }
    public void setIban(String iban) { this.iban = iban; }

    public Integer getBankId() { return bankId; }
    public void setBankId(Integer bankId) { this.bankId = bankId; }

    public double getBalance() { return balance; }
    public void setBalance(double balance) { this.balance = balance; }

    public double getRevenu() { return revenu; }
    public void setRevenu(double revenu) { this.revenu = revenu; }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public boolean analyserDossier(double amount, double rate, int duration) {
        // Basic logic for credit analysis
        double score = (revenu * 0.4) - (amount / duration);
        return score > 0;
    }

    public boolean isAdmin() {
        return "ADMIN".equals(role);
    }
}
