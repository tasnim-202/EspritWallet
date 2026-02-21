package com.espritwallet.dao;

import com.espritwallet.model.DigitalCheque;
import com.espritwallet.utils.DatabaseConnection;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class DigitalChequeDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    public boolean create(DigitalCheque dc) {
        String sql = "INSERT INTO digital_cheques (cheque_number, sender_id, receiver_id, receiver_iban, amount, secure_token, expiration_date, status) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, dc.getChequeNumber());
            ps.setInt(2, dc.getSenderId());
            if (dc.getReceiverId() != null) ps.setInt(3, dc.getReceiverId()); else ps.setNull(3, Types.INTEGER);
            ps.setString(4, dc.getReceiverIban());
            ps.setDouble(5, dc.getAmount());
            ps.setString(6, dc.getSecureToken());
            ps.setDate(7, Date.valueOf(dc.getExpirationDate()));
            ps.setString(8, dc.getStatus().name());

            if (ps.executeUpdate() > 0) {
                try (ResultSet rs = ps.getGeneratedKeys()) {
                    if (rs.next()) dc.setId(rs.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public DigitalCheque findByNumber(String number) {
        String sql = "SELECT * FROM digital_cheques WHERE cheque_number = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, number);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean update(DigitalCheque dc) {
        String sql = "UPDATE digital_cheques SET status = ?, failed_attempts = ?, redeemed_at = ?, receiver_id = ?, receiver_iban = ? WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, dc.getStatus().name());
            ps.setInt(2, dc.getFailedAttempts());
            ps.setTimestamp(3, dc.getRedeemedAt() != null ? Timestamp.valueOf(dc.getRedeemedAt()) : null);
            if (dc.getReceiverId() != null) ps.setInt(4, dc.getReceiverId()); else ps.setNull(4, Types.INTEGER);
            ps.setString(5, dc.getReceiverIban());
            ps.setInt(6, dc.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public void logAttempt(int chequeId, String action, Integer userId, String details) {
        String sql = "INSERT INTO digital_cheque_logs (cheque_id, action, user_id, details) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, chequeId);
            ps.setString(2, action);
            if (userId != null) ps.setInt(3, userId); else ps.setNull(3, Types.INTEGER);
            ps.setString(4, details);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    /**
     * ATOMIC Wallet-to-Wallet Redemption
     */
    public boolean performW2WRedemption(DigitalCheque dc, int receiverId) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getInstance().getConnection();
            conn.setAutoCommit(false); // Start Transaction

            // 1. Debit Sender Account
            String debitSql = "UPDATE accounts SET balance = balance - ? WHERE id_user = ? AND balance >= ?";
            try (PreparedStatement psDebit = conn.prepareStatement(debitSql)) {
                psDebit.setDouble(1, dc.getAmount());
                psDebit.setInt(2, dc.getSenderId());
                psDebit.setDouble(3, dc.getAmount());
                if (psDebit.executeUpdate() == 0) {
                    conn.rollback();
                    return false;
                }
            }

            // 2. Credit Receiver Account
            String creditSql = "UPDATE accounts SET balance = balance + ? WHERE id_user = ?";
            try (PreparedStatement psCredit = conn.prepareStatement(creditSql)) {
                psCredit.setDouble(1, dc.getAmount());
                psCredit.setInt(2, receiverId);
                psCredit.executeUpdate();
            }

            // 3. Update Sync in users table (if duplicated balance exists there for UI)
            String syncSender = "UPDATE users SET balance = balance - ? WHERE id_user = ?";
            try (PreparedStatement ps = conn.prepareStatement(syncSender)) {
                ps.setDouble(1, dc.getAmount());
                ps.setInt(2, dc.getSenderId());
                ps.executeUpdate();
            }
            String syncReceiver = "UPDATE users SET balance = balance + ? WHERE id_user = ?";
            try (PreparedStatement ps = conn.prepareStatement(syncReceiver)) {
                ps.setDouble(1, dc.getAmount());
                ps.setInt(2, receiverId);
                ps.executeUpdate();
            }

            // 4. Update Cheque Status
            String chequeSql = "UPDATE digital_cheques SET status = 'REDEEMED', redeemed_at = NOW(), receiver_id = ? WHERE id = ?";
            try (PreparedStatement psCheque = conn.prepareStatement(chequeSql)) {
                psCheque.setInt(1, receiverId);
                psCheque.setInt(2, dc.getId());
                psCheque.executeUpdate();
            }

            conn.commit(); // Success
            return true;
        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            e.printStackTrace();
        } finally {
            if (conn != null) try { conn.setAutoCommit(true); } catch (SQLException ex) { ex.printStackTrace(); }
        }
        return false;
    }

    private DigitalCheque mapRow(ResultSet rs) throws SQLException {
        DigitalCheque dc = new DigitalCheque();
        dc.setId(rs.getInt("id"));
        dc.setChequeNumber(rs.getString("cheque_number"));
        dc.setSenderId(rs.getInt("sender_id"));
        int rid = rs.getInt("receiver_id");
        if (!rs.wasNull()) dc.setReceiverId(rid);
        dc.setReceiverIban(rs.getString("receiver_iban"));
        dc.setAmount(rs.getDouble("amount"));
        dc.setSecureToken(rs.getString("secure_token"));
        dc.setStatus(DigitalCheque.Status.valueOf(rs.getString("status")));
        dc.setExpirationDate(rs.getDate("expiration_date").toLocalDate());
        dc.setFailedAttempts(rs.getInt("failed_attempts"));
        Timestamp tc = rs.getTimestamp("created_at");
        if (tc != null) dc.setCreatedAt(tc.toLocalDateTime());
        Timestamp tr = rs.getTimestamp("redeemed_at");
        if (tr != null) dc.setRedeemedAt(tr.toLocalDateTime());
        return dc;
    }
}
