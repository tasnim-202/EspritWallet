package com.espritwallet.model;

import java.time.LocalDateTime;

/**
 * OtpCode model – represents a row in the 'otp_codes' table.
 */
public class OtpCode {

    private int id;
    private int userId;
    private String code;
    private String purpose;
    private LocalDateTime expiresAt;
    private boolean used;

    public OtpCode() {}

    public OtpCode(int userId, String code, String purpose, LocalDateTime expiresAt) {
        this.userId = userId;
        this.code = code;
        this.purpose = purpose;
        this.expiresAt = expiresAt;
        this.used = false;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }

    public String getPurpose() { return purpose; }
    public void setPurpose(String purpose) { this.purpose = purpose; }

    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }

    public boolean isUsed() { return used; }
    public void setUsed(boolean used) { this.used = used; }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }
}
