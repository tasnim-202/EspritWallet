package com.espritwallet.dao;

import com.espritwallet.model.Retard;
import com.espritwallet.utils.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * RetardDAO – CRUD for the 'retard' table.
 */
public class RetardDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    public boolean create(Retard r) {
        String sql = "INSERT INTO retard (idEcheance, nbJoursRetard, penalite) VALUES (?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setInt(1, r.getIdEcheance());
            ps.setInt(2, r.getNbJoursRetard());
            ps.setDouble(3, r.getPenalite());

            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) r.setIdRetard(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public Retard findByEcheance(int idEcheance) {
        String sql = "SELECT * FROM retard WHERE idEcheance = ?";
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

    public List<Retard> findAll() {
        List<Retard> list = new ArrayList<>();
        String sql = "SELECT * FROM retard";
        try (Connection conn = getConn();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private Retard mapRow(ResultSet rs) throws SQLException {
        return new Retard(
            rs.getInt("idRetard"),
            rs.getInt("idEcheance"),
            rs.getInt("nbJoursRetard"),
            rs.getDouble("penalite")
        );
    }

    public void upsertByEcheanceId(Connection conn, int idEcheance, int nbJoursRetard, double penalite) throws SQLException {
        // Check if exists
        String checkSql = "SELECT idRetard FROM retard WHERE idEcheance = ?";
        int existingId = -1;
        try (PreparedStatement ps = conn.prepareStatement(checkSql)) {
            ps.setInt(1, idEcheance);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) existingId = rs.getInt(1);
            }
        }

        if (existingId != -1) {
            // Update
            String updateSql = "UPDATE retard SET nbJoursRetard = ?, penalite = ? WHERE idRetard = ?";
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setInt(1, nbJoursRetard);
                ps.setDouble(2, penalite);
                ps.setInt(3, existingId);
                ps.executeUpdate();
            }
        } else {
            // Insert
            String insertSql = "INSERT INTO retard(idEcheance, nbJoursRetard, penalite) VALUES (?,?,?)";
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setInt(1, idEcheance);
                ps.setInt(2, nbJoursRetard);
                ps.setDouble(3, penalite);
                ps.executeUpdate();
            }
        }
    }
}
