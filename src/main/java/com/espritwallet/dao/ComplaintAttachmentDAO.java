package com.espritwallet.dao;

import com.espritwallet.model.ComplaintAttachment;
import com.espritwallet.utils.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ComplaintAttachmentDAO {
    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    public boolean create(ComplaintAttachment attachment) {
        String sql = "INSERT INTO complaint_attachments (complaint_id, file_name, file_path) VALUES (?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, attachment.getComplaintId());
            ps.setString(2, attachment.getFileName());
            ps.setString(3, attachment.getFilePath());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) attachment.setId(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<ComplaintAttachment> findByComplaint(int complaintId) {
        List<ComplaintAttachment> list = new ArrayList<>();
        String sql = "SELECT * FROM complaint_attachments WHERE complaint_id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, complaintId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    ComplaintAttachment a = new ComplaintAttachment();
                    a.setId(rs.getInt("id"));
                    a.setComplaintId(rs.getInt("complaint_id"));
                    a.setFileName(rs.getString("file_name"));
                    a.setFilePath(rs.getString("file_path"));
                    a.setUploadedAt(rs.getTimestamp("uploaded_at").toLocalDateTime());
                    list.add(a);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }
}
