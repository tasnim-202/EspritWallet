package com.espritwallet.dao;

import com.espritwallet.model.Cheque;
import com.espritwallet.utils.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class ChequeDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    public boolean create(Cheque cheque) {
        String sql = "INSERT INTO cheques (cheque_number, sender_id, receiver_iban, receiver_bank_id, amount, issue_date, expiry_date, status, clearing_status, description, clearing_reference, secure_token) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, cheque.getChequeNumber());
            ps.setInt(2, cheque.getSenderId());
            ps.setString(3, cheque.getReceiverIban());
            ps.setInt(4, cheque.getReceiverBankId());
            ps.setDouble(5, cheque.getAmount());
            ps.setDate(6, Date.valueOf(cheque.getIssueDate()));
            ps.setDate(7, Date.valueOf(cheque.getExpiryDate()));
            ps.setString(8, cheque.getStatus().name());
            ps.setString(9, cheque.getClearingStatus().name());
            ps.setString(10, cheque.getDescription());
            ps.setString(11, cheque.getClearingReference());
            ps.setString(12, cheque.getSecureToken());

            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) cheque.setId(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            System.err.println("[ChequeDAO] SQL Error creating cheque " + cheque.getChequeNumber() + ": " + e.getMessage());
            System.err.println("[ChequeDAO] Params: Sender=" + cheque.getSenderId() + ", IBAN=" + cheque.getReceiverIban() + ", Bank=" + cheque.getReceiverBankId());
            e.printStackTrace();
            throw new RuntimeException("Erreur Base de Données: " + e.getMessage());
        }
        return false;
    }

    public List<Cheque> findAll() {
        List<Cheque> list = new ArrayList<>();
        String sql = "SELECT * FROM cheques ORDER BY created_at DESC";
        try (Connection conn = getConn();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<Cheque> findBySender(int senderId) {
        List<Cheque> list = new ArrayList<>();
        String sql = "SELECT * FROM cheques WHERE sender_id = ? ORDER BY created_at DESC";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, senderId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<Cheque> findByReceiverIban(String iban) {
        List<Cheque> list = new ArrayList<>();
        String sql = "SELECT * FROM cheques WHERE receiver_iban = ? ORDER BY created_at DESC";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, iban);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<Cheque> findByDateRange(LocalDate from, LocalDate to) {
        List<Cheque> list = new ArrayList<>();
        String sql = "SELECT * FROM cheques WHERE issue_date BETWEEN ? AND ? ORDER BY created_at DESC";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(from));
            ps.setDate(2, Date.valueOf(to));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public Cheque findById(int id) {
        String sql = "SELECT * FROM cheques WHERE id = ?";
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

    public boolean update(Cheque cheque) {
        String sql = "UPDATE cheques SET status = ?, clearing_status = ?, validation_date = ?, admin_id = ?, clearing_reference = ?, expiry_date = ? WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cheque.getStatus().name());
            ps.setString(2, cheque.getClearingStatus().name());
            ps.setTimestamp(3, cheque.getValidationDate() != null ? Timestamp.valueOf(cheque.getValidationDate()) : null);
            if (cheque.getAdminId() != null) ps.setInt(4, cheque.getAdminId()); else ps.setNull(4, Types.INTEGER);
            ps.setString(5, cheque.getClearingReference());
            ps.setDate(6, Date.valueOf(cheque.getExpiryDate()));
            ps.setInt(7, cheque.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean fullUpdate(Cheque cheque) {
        String sql = "UPDATE cheques SET cheque_number = ?, receiver_iban = ?, receiver_bank_id = ?, amount = ?, "
                   + "issue_date = ?, expiry_date = ?, status = ?, clearing_status = ?, description = ? WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, cheque.getChequeNumber());
            ps.setString(2, cheque.getReceiverIban());
            ps.setInt(3, cheque.getReceiverBankId());
            ps.setDouble(4, cheque.getAmount());
            ps.setDate(5, Date.valueOf(cheque.getIssueDate()));
            ps.setDate(6, Date.valueOf(cheque.getExpiryDate()));
            ps.setString(7, cheque.getStatus().name());
            ps.setString(8, cheque.getClearingStatus().name());
            ps.setString(9, cheque.getDescription());
            ps.setInt(10, cheque.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /** Soft delete: sets status to CANCELLED only if currently PENDING */
    public boolean softDelete(int id) {
        String sql = "UPDATE cheques SET status = 'CANCELLED' WHERE id = ? AND status = 'PENDING'";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /** Update expiry date only if cheque is still PENDING */
    public boolean updateExpiryDate(int id, LocalDate newExpiry) {
        String sql = "UPDATE cheques SET expiry_date = ? WHERE id = ? AND status = 'PENDING'";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(newExpiry));
            ps.setInt(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /** Hard delete only if status is REJECTED */
    public boolean deleteRejected(int id) {
        String sql = "DELETE FROM cheques WHERE id = ? AND status = 'REJECTED'";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /**
     * Marks a VALIDATED cheque as REDEEMED (cashed by beneficiary).
     * Sets validation_date to current timestamp as the redemption timestamp.
     */
    public boolean markRedeemed(int id) {
        String sql = "UPDATE cheques SET status = 'REDEEMED', validation_date = NOW() WHERE id = ? AND status = 'VALIDATED'";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean delete(int id) {
        String sql = "DELETE FROM cheques WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private Cheque mapRow(ResultSet rs) throws SQLException {
        Cheque c = new Cheque();
        c.setId(rs.getInt("id"));
        c.setChequeNumber(rs.getString("cheque_number"));
        c.setSenderId(rs.getInt("sender_id"));
        c.setReceiverIban(rs.getString("receiver_iban"));
        c.setReceiverBankId(rs.getInt("receiver_bank_id"));
        c.setAmount(rs.getDouble("amount"));
        c.setIssueDate(rs.getDate("issue_date").toLocalDate());
        c.setExpiryDate(rs.getDate("expiry_date").toLocalDate());
        c.setStatus(Cheque.Status.valueOf(rs.getString("status")));
        c.setClearingStatus(Cheque.ClearingStatus.valueOf(rs.getString("clearing_status")));
        Timestamp tv = rs.getTimestamp("validation_date");
        if (tv != null) c.setValidationDate(tv.toLocalDateTime());
        int adminId = rs.getInt("admin_id");
        if (!rs.wasNull()) c.setAdminId(adminId);
        c.setClearingReference(rs.getString("clearing_reference"));
        c.setDescription(rs.getString("description"));
        try { c.setSecureToken(rs.getString("secure_token")); } catch (SQLException ignored) {}
        try { c.setFailedAttempts(rs.getInt("failed_attempts")); } catch (SQLException ignored) {}
        Timestamp tc = rs.getTimestamp("created_at");
        if (tc != null) c.setCreatedAt(tc.toLocalDateTime());
        return c;
    }

    /** Increment the failed_attempts counter for a cheque */
    public boolean incrementFailedAttempts(int chequeId) {
        String sql = "UPDATE cheques SET failed_attempts = failed_attempts + 1 WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, chequeId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    /** Block a cheque by setting status to CANCELLED */
    public boolean blockCheque(int chequeId) {
        String sql = "UPDATE cheques SET status = 'CANCELLED' WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, chequeId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }
}
