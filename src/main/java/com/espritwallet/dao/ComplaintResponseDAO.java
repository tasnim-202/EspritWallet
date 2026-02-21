package com.espritwallet.dao;

import com.espritwallet.model.ComplaintResponse;
import com.espritwallet.utils.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ComplaintResponseDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    public boolean create(ComplaintResponse response) {
        String sql = "INSERT INTO complaint_responses (complaint_id, responder_id, message) VALUES (?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, response.getComplaintId());
            ps.setInt(2, response.getResponderId());
            ps.setString(3, response.getMessage());

            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) response.setId(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<ComplaintResponse> findByComplaint(int complaintId) {
        List<ComplaintResponse> list = new ArrayList<>();
        String sql = "SELECT r.*, u.first_name, u.last_name FROM complaint_responses r JOIN users u ON r.responder_id = u.id_user WHERE r.complaint_id = ? ORDER BY r.created_at ASC";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, complaintId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private ComplaintResponse mapRow(ResultSet rs) throws SQLException {
        ComplaintResponse r = new ComplaintResponse();
        r.setId(rs.getInt("id"));
        r.setComplaintId(rs.getInt("complaint_id"));
        r.setResponderId(rs.getInt("responder_id"));
        r.setMessage(rs.getString("message"));
        r.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        
        // Joined user name
        String fullName = rs.getString("first_name") + " " + rs.getString("last_name");
        r.setResponderName(fullName);
        
        return r;
    }
}
