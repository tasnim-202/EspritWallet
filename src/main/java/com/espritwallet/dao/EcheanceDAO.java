package com.espritwallet.dao;

import com.espritwallet.model.Echeance;
import com.espritwallet.utils.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * EcheanceDAO – CRUD for the 'echeance' table.
 */
public class EcheanceDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    public boolean create(Echeance e) {
        String sql = "INSERT INTO echeance (idCredit, dateEcheance, montantDu, statut) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, e.getIdCredit());
            ps.setDate(2, Date.valueOf(e.getDateEcheance()));
            ps.setDouble(3, e.getMontantDu());
            ps.setString(4, e.getStatut());

            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) e.setIdEcheance(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return false;
    }

    public boolean update(Echeance e) {
        String sql = "UPDATE echeance SET dateEcheance = ?, montantDu = ?, statut = ? WHERE idEcheance = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setDate(1, Date.valueOf(e.getDateEcheance()));
            ps.setDouble(2, e.getMontantDu());
            ps.setString(3, e.getStatut());
            ps.setInt(4, e.getIdEcheance());
            return ps.executeUpdate() > 0;
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return false;
    }

    public List<Echeance> findByCredit(int idCredit) {
        List<Echeance> list = new ArrayList<>();
        String sql = "SELECT * FROM echeance WHERE idCredit = ? ORDER BY dateEcheance";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idCredit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return list;
    }

    public Echeance findById(int idEcheance) {
        String sql = "SELECT * FROM echeance WHERE idEcheance = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idEcheance);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException ex) {
            ex.printStackTrace();
        }
        return null;
    }

    private Echeance mapRow(ResultSet rs) throws SQLException {
        return new Echeance(
            rs.getInt("idEcheance"),
            rs.getInt("idCredit"),
            rs.getDate("dateEcheance").toLocalDate(),
            rs.getDouble("montantDu"),
            rs.getString("statut")
        );
    }
}
