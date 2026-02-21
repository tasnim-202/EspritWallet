package com.espritwallet.model;

import java.time.LocalDateTime;

public class ComplaintResponse {
    private int id;
    private int complaintId;
    private int responderId;
    private String responderName; // Joined from User
    private String message;
    private LocalDateTime createdAt;

    public ComplaintResponse() {}

    public ComplaintResponse(int complaintId, int responderId, String message) {
        this.complaintId = complaintId;
        this.responderId = responderId;
        this.message = message;
        this.createdAt = LocalDateTime.now();
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getComplaintId() { return complaintId; }
    public void setComplaintId(int complaintId) { this.complaintId = complaintId; }

    public int getResponderId() { return responderId; }
    public void setResponderId(int responderId) { this.responderId = responderId; }

    public String getResponderName() { return responderName; }
    public void setResponderName(String responderName) { this.responderName = responderName; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
