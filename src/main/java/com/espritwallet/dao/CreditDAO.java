package com.espritwallet.dao;

import com.espritwallet.model.Credit;
import com.espritwallet.utils.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CreditDAO {

    public void create(Credit c) throws SQLException {
        String sql = "INSERT INTO credits (user_id, amount, interest_rate, duration_months, monthly_payment, total_amount, status) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, c.getUserId());
            ps.setBigDecimal(2, c.getAmount());
            ps.setBigDecimal(3, c.getInterestRate());
            ps.setInt(4, c.getDurationMonths());
            ps.setBigDecimal(5, c.getMonthlyPayment());
            ps.setBigDecimal(6, c.getTotalAmount());
            ps.setString(7, c.getStatus().name());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) c.setId(rs.getInt(1));
            }
        }
    }

    public List<Credit> findAll() throws SQLException {
        String sql = "SELECT c.*, CONCAT(u.first_name, ' ', u.last_name) as user_name FROM credits c " +
                     "JOIN users u ON c.user_id = u.id_user ORDER BY c.request_date DESC";
        List<Credit> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                Credit c = map(rs);
                c.setUserName(rs.getString("user_name"));
                out.add(c);
            }
        }
        return out;
    }

    public List<Credit> findByUser(int userId) throws SQLException {
        String sql = "SELECT c.*, CONCAT(u.first_name, ' ', u.last_name) as user_name FROM credits c " +
                     "JOIN users u ON c.user_id = u.id_user WHERE c.user_id = ? ORDER BY c.request_date DESC";
        List<Credit> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Credit c = map(rs);
                    c.setUserName(rs.getString("user_name"));
                    out.add(c);
                }
            }
        }
        return out;
    }

    public void update(Credit c) throws SQLException {
        String sql = "UPDATE credits SET interest_rate = ?, status = ?, approval_date = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBigDecimal(1, c.getInterestRate());
            ps.setString(2, c.getStatus().name());
            ps.setTimestamp(3, c.getApprovalDate() != null ? Timestamp.valueOf(c.getApprovalDate()) : null);
            ps.setInt(4, c.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        // Restricted to pending in service/controller usually, but DAO provides the hammer
        String sql = "DELETE FROM credits WHERE id = ?";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private List<Credit> listFromSql(String sql) throws SQLException {
        List<Credit> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) out.add(map(rs));
        }
        return out;
    }

    private Credit map(ResultSet rs) throws SQLException {
        Credit c = new Credit();
        c.setId(rs.getInt("id"));
        c.setUserId(rs.getInt("user_id"));
        c.setAmount(rs.getBigDecimal("amount"));
        c.setInterestRate(rs.getBigDecimal("interest_rate"));
        c.setDurationMonths(rs.getInt("duration_months"));
        c.setMonthlyPayment(rs.getBigDecimal("monthly_payment"));
        c.setTotalAmount(rs.getBigDecimal("total_amount"));
        c.setStatus(Credit.Status.valueOf(rs.getString("status")));
        c.setRequestDate(rs.getTimestamp("request_date").toLocalDateTime());
        Timestamp approval = rs.getTimestamp("approval_date");
        if (approval != null) c.setApprovalDate(approval.toLocalDateTime());
        return c;
    }
}
