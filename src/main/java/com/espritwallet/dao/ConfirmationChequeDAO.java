package com.espritwallet.dao;

import com.espritwallet.model.ConfirmationCheque;
import com.espritwallet.utils.DatabaseConnection;

import java.sql.*;

/**
 * ConfirmationChequeDAO – CRUD for the 'cheque_confirmations' table.
 */
public class ConfirmationChequeDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    public boolean create(ConfirmationCheque conf) {
        String sql = "INSERT INTO cheque_confirmations (cheque_id, code_confirmation, "
                   + "methode_confirmation, ip_address) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, conf.getChequeId());
            ps.setString(2, conf.getCodeConfirmation());
            ps.setString(3, conf.getMethodeConfirmation().name());
            ps.setString(4, conf.getIpAddress());

            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) conf.setId(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public ConfirmationCheque findByChequeId(int chequeId) {
        String sql = "SELECT * FROM cheque_confirmations WHERE cheque_id = ? "
                   + "ORDER BY id DESC LIMIT 1";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, chequeId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public boolean confirm(int confirmationId) {
        String sql = "UPDATE cheque_confirmations SET statut = 'CONFIRME', "
                   + "date_confirmation = NOW() WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, confirmationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean incrementTentatives(int confirmationId) {
        String sql = "UPDATE cheque_confirmations SET tentatives = tentatives + 1 WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, confirmationId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private ConfirmationCheque mapRow(ResultSet rs) throws SQLException {
        ConfirmationCheque c = new ConfirmationCheque();
        c.setId(rs.getInt("id"));
        c.setChequeId(rs.getInt("cheque_id"));
        c.setCodeConfirmation(rs.getString("code_confirmation"));
        String methode = rs.getString("methode_confirmation");
        if (methode != null) {
            c.setMethodeConfirmation(ConfirmationCheque.MethodeConfirmation.valueOf(methode));
        }
        c.setTentatives(rs.getInt("tentatives"));
        Timestamp ts = rs.getTimestamp("date_envoi");
        if (ts != null) c.setDateEnvoi(ts.toLocalDateTime());
        Timestamp tc = rs.getTimestamp("date_confirmation");
        if (tc != null) c.setDateConfirmation(tc.toLocalDateTime());
        c.setIpAddress(rs.getString("ip_address"));
        String statut = rs.getString("statut");
        if (statut != null) {
            c.setStatut(ConfirmationCheque.Statut.valueOf(statut));
        }
        return c;
    }
}
