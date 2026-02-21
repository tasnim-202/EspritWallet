package com.espritwallet.dao;

import com.espritwallet.model.ChequeNumerique;
import com.espritwallet.utils.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * ChequeNumeriqueDAO – CRUD for the 'cheques' table.
 */
public class ChequeNumeriqueDAO {

    private Connection getConn() {
        return DatabaseConnection.getInstance().getConnection();
    }

    public boolean create(ChequeNumerique cheque) {
        String sql = "INSERT INTO cheques (numero_cheque, montant, devise, date_emission, date_echeance, "
                   + "beneficiaire_nom, beneficiaire_compte, emetteur_id, statut, signature_numerique) "
                   + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, cheque.getNumeroCheque());
            ps.setDouble(2, cheque.getMontant());
            ps.setString(3, cheque.getDevise() != null ? cheque.getDevise() : "TND");
            ps.setDate(4, Date.valueOf(cheque.getDateEmission()));
            ps.setDate(5, Date.valueOf(cheque.getDateEcheance()));
            ps.setString(6, cheque.getBeneficiairenom());
            ps.setString(7, cheque.getBeneficiaireCompte());
            ps.setInt(8, cheque.getEmetteurId());
            ps.setString(9, cheque.getStatut() != null ? cheque.getStatut().name() : "BROUILLON");
            ps.setString(10, cheque.getSignatureNumerique());

            int rows = ps.executeUpdate();
            if (rows > 0) {
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) cheque.setId(keys.getInt(1));
                }
                return true;
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean update(ChequeNumerique cheque) {
        String sql = "UPDATE cheques SET numero_cheque = ?, montant = ?, devise = ?, "
                   + "date_emission = ?, date_echeance = ?, beneficiaire_nom = ?, "
                   + "beneficiaire_compte = ?, emetteur_id = ?, statut = ?, signature_numerique = ? "
                   + "WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, cheque.getNumeroCheque());
            ps.setDouble(2, cheque.getMontant());
            ps.setString(3, cheque.getDevise());
            ps.setDate(4, Date.valueOf(cheque.getDateEmission()));
            ps.setDate(5, Date.valueOf(cheque.getDateEcheance()));
            ps.setString(6, cheque.getBeneficiairenom());
            ps.setString(7, cheque.getBeneficiaireCompte());
            ps.setInt(8, cheque.getEmetteurId());
            ps.setString(9, cheque.getStatut() != null ? cheque.getStatut().name() : "BROUILLON");
            ps.setString(10, cheque.getSignatureNumerique());
            ps.setInt(11, cheque.getId());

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

    public ChequeNumerique findById(int id) {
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

    public List<ChequeNumerique> findAll() {
        List<ChequeNumerique> list = new ArrayList<>();
        String sql = "SELECT * FROM cheques ORDER BY date_creation DESC";
        try (Connection conn = getConn();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<ChequeNumerique> findByEmetteur(int emetteurId) {
        List<ChequeNumerique> list = new ArrayList<>();
        String sql = "SELECT * FROM cheques WHERE emetteur_id = ? ORDER BY date_creation DESC";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, emetteurId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public boolean updateStatut(int chequeId, ChequeNumerique.Statut statut) {
        String sql = "UPDATE cheques SET statut = ? WHERE id = ?";
        try (Connection conn = getConn();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, statut.name());
            ps.setInt(2, chequeId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    private ChequeNumerique mapRow(ResultSet rs) throws SQLException {
        ChequeNumerique c = new ChequeNumerique();
        c.setId(rs.getInt("id"));
        c.setNumeroCheque(rs.getString("numero_cheque"));
        c.setMontant(rs.getDouble("montant"));
        c.setDevise(rs.getString("devise"));
        c.setDateEmission(rs.getDate("date_emission").toLocalDate());
        c.setDateEcheance(rs.getDate("date_echeance").toLocalDate());
        c.setBeneficiairenom(rs.getString("beneficiaire_nom"));
        c.setBeneficiaireCompte(rs.getString("beneficiaire_compte"));
        c.setEmetteurId(rs.getInt("emetteur_id"));
        String statStr = rs.getString("statut");
        if (statStr != null) {
            try {
                c.setStatut(ChequeNumerique.Statut.valueOf(statStr));
            } catch (IllegalArgumentException e) {
                c.setStatut(ChequeNumerique.Statut.BROUILLON);
            }
        }
        c.setSignatureNumerique(rs.getString("signature_numerique"));
        Timestamp tc = rs.getTimestamp("date_creation");
        if (tc != null) c.setDateCreation(tc.toLocalDateTime());
        Timestamp tm = rs.getTimestamp("date_modification");
        if (tm != null) c.setDateModification(tm.toLocalDateTime());
        return c;
    }
}
