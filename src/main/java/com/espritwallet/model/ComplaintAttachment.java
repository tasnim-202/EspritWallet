package com.espritwallet.model;

import java.time.LocalDateTime;

public class ComplaintAttachment {
    private int id;
    private int complaintId;
    private String fileName;
    private String filePath;
    private LocalDateTime uploadedAt;

    public ComplaintAttachment() {}

    public ComplaintAttachment(int complaintId, String fileName, String filePath) {
        this.complaintId = complaintId;
        this.fileName = fileName;
        this.filePath = filePath;
        this.uploadedAt = LocalDateTime.now();
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getComplaintId() { return complaintId; }
    public void setComplaintId(int complaintId) { this.complaintId = complaintId; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getFilePath() { return filePath; }
    public void setFilePath(String filePath) { this.filePath = filePath; }

    public LocalDateTime getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }
}
