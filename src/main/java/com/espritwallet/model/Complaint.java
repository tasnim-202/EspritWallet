package com.espritwallet.model;

import java.time.LocalDateTime;

public class Complaint {
    public enum Category {
        Cheque, Transfer, Account, Other
    }

    public enum Status {
        PENDING, IN_REVIEW, RESOLVED, REJECTED
    }

    public enum Priority {
        LOW, MEDIUM, HIGH
    }

    private int id;
    private int userId;
    private Category category;
    private String title;
    private String description;
    private Status status = Status.PENDING;
    private Priority priority = Priority.MEDIUM;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Helper for table view - maybe user name
    private String userName; 

    public Complaint() {}

    public Complaint(int userId, Category category, String title, String description, Priority priority) {
        this.userId = userId;
        this.category = category;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.status = Status.PENDING;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    // Getters and Setters
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }

    public Priority getPriority() { return priority; }
    public void setPriority(Priority priority) { this.priority = priority; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public String getUserName() { return userName; }
    public void setUserName(String userName) { this.userName = userName; }
}
