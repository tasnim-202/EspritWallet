package com.espritwallet.dao;

import com.espritwallet.model.Complaint;
import com.espritwallet.utils.DatabaseConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class ComplaintDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    public boolean create(Complaint complaint) {
        String sql = "INSERT INTO complaints (user_id, category, title, description, status, priority) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, complaint.getUserId());
            ps.setString(2, complaint.getCategory().name());
            ps.setString(3, complaint.getTitle());
            ps.setString(4, complaint.getDescription());
            ps.setString(5, complaint.getStatus().name());
            ps.setString(6, complaint.getPriority().name());

            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) complaint.setId(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean update(Complaint complaint) {
        String sql = "UPDATE complaints SET category = ?, title = ?, description = ?, status = ?, priority = ?, updated_at = NOW() WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, complaint.getCategory().name());
            ps.setString(2, complaint.getTitle());
            ps.setString(3, complaint.getDescription());
            ps.setString(4, complaint.getStatus().name());
            ps.setString(5, complaint.getPriority().name());
            ps.setInt(6, complaint.getId());

            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
    
    public boolean updateStatus(int id, Complaint.Status status) {
        String sql = "UPDATE complaints SET status = ?, updated_at = NOW() WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status.name());
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM complaints WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public Complaint findById(int id) {
        String sql = "SELECT c.*, u.first_name, u.last_name FROM complaints c JOIN users u ON c.user_id = u.id_user WHERE c.id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Complaint> findByUser(int userId) {
        List<Complaint> list = new ArrayList<>();
        String sql = "SELECT c.*, u.first_name, u.last_name FROM complaints c JOIN users u ON c.user_id = u.id_user WHERE c.user_id = ? ORDER BY c.created_at DESC";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<Complaint> findAll() {
        List<Complaint> list = new ArrayList<>();
        String sql = "SELECT c.*, u.first_name, u.last_name FROM complaints c JOIN users u ON c.user_id = u.id_user ORDER BY c.created_at DESC";
        try (Connection conn = getConn();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private Complaint mapRow(ResultSet rs) throws SQLException {
        Complaint c = new Complaint();
        c.setId(rs.getInt("id"));
        c.setUserId(rs.getInt("user_id"));
        c.setCategory(Complaint.Category.valueOf(rs.getString("category")));
        c.setTitle(rs.getString("title"));
        c.setDescription(rs.getString("description"));
        c.setStatus(Complaint.Status.valueOf(rs.getString("status")));
        c.setPriority(Complaint.Priority.valueOf(rs.getString("priority")));
        c.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        c.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        
        // Joined user name
        String fullName = rs.getString("first_name") + " " + rs.getString("last_name");
        c.setUserName(fullName);
        
        return c;
    }
}
