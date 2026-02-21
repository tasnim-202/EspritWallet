package com.espritwallet.dao;

import com.espritwallet.model.DossierClient;
import com.espritwallet.utils.DatabaseConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DossierClientDAO – CRUD for the 'dossier_client' table.
 */
public class DossierClientDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    public boolean create(DossierClient d) {
        String sql = "INSERT INTO dossier_client (num_dossier, id_user, statut, dateDemande) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            if (d.getNumDossier() != null) ps.setInt(1, d.getNumDossier());
            else ps.setNull(1, Types.INTEGER);
            ps.setInt(2, d.getIdUser());
            ps.setString(3, d.getStatut());
            ps.setDate(4, Date.valueOf(d.getDateDemande()));

            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) d.setIdDossier(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean update(DossierClient d) {
        String sql = "UPDATE dossier_client SET num_dossier = ?, statut = ?, dateDemande = ? WHERE idDossier = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (d.getNumDossier() != null) ps.setInt(1, d.getNumDossier());
            else ps.setNull(1, Types.INTEGER);
            ps.setString(2, d.getStatut());
            ps.setDate(3, Date.valueOf(d.getDateDemande()));
            ps.setInt(4, d.getIdDossier());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean delete(int idDossier) {
        String sql = "DELETE FROM dossier_client WHERE idDossier = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idDossier);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public DossierClient findById(int idDossier) {
        String sql = "SELECT * FROM dossier_client WHERE idDossier = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idDossier);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return mapRow(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<DossierClient> findByUser(int idUser) {
        List<DossierClient> list = new ArrayList<>();
        String sql = "SELECT * FROM dossier_client WHERE id_user = ? ORDER BY dateDemande DESC";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, idUser);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<DossierClient> findAll() {
        List<DossierClient> list = new ArrayList<>();
        String sql = "SELECT * FROM dossier_client ORDER BY dateDemande DESC";
        try (Connection conn = getConn();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private DossierClient mapRow(ResultSet rs) throws SQLException {
        DossierClient d = new DossierClient();
        d.setIdDossier(rs.getInt("idDossier"));
        int numD = rs.getInt("num_dossier");
        d.setNumDossier(rs.wasNull() ? null : numD);
        d.setIdUser(rs.getInt("id_user"));
        d.setStatut(rs.getString("statut"));
        Date dt = rs.getDate("dateDemande");
        if (dt != null) d.setDateDemande(dt.toLocalDate());
        return d;
    }
}
