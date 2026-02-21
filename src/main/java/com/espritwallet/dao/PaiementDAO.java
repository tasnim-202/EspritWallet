package com.espritwallet.dao;

import com.espritwallet.model.Paiement;
import com.espritwallet.utils.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * PaiementDAO – CRUD for the 'paiement' table.
 */
public class PaiementDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    public boolean create(Paiement p) {
        String sql = "INSERT INTO paiement (idEcheance, datePaiement, montantPaye, modePaiement) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, p.getIdEcheance());
            ps.setDate(2, Date.valueOf(p.getDatePaiement()));
            ps.setDouble(3, p.getMontantPaye());
            ps.setString(4, p.getModePaiement());

            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) p.setIdPaiement(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public Paiement findByEcheance(int idEcheance) {
        String sql = "SELECT * FROM paiement WHERE idEcheance = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idEcheance);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<Paiement> findAll() {
        List<Paiement> list = new ArrayList<>();
        String sql = "SELECT * FROM paiement ORDER BY datePaiement DESC";
        try (Connection conn = getConn();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private Paiement mapRow(ResultSet rs) throws SQLException {
        return new Paiement(
            rs.getInt("idPaiement"),
            rs.getInt("idEcheance"),
            rs.getDate("datePaiement").toLocalDate(),
            rs.getDouble("montantPaye"),
            rs.getString("modePaiement")
        );
    }
}
