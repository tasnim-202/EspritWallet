package com.espritwallet.dao;

import com.espritwallet.utils.DatabaseConnection;

import com.espritwallet.model.Credit;
import com.espritwallet.model.CreditCardRow;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public final class CreditDashboardDAO {

    public List<CreditCardRow> listCreditsByUser(int userId, int limit) throws SQLException {
        String sql = "SELECT c.idCredit, c.montant, c.tauxInteret, c.duree, " +
                " d.dateDemande, d.statut, d.num_dossier, " +
                " u.first_name, u.last_name, u.email, u.revenu, " +
                " COALESCE(r.penalite, 0) AS penalite " +
                "FROM credits c " +
                "JOIN dossier_client d ON d.idDossier = c.idDossier " +
                "JOIN users u ON u.id_user = d.id_user " +
                "LEFT JOIN echeance e ON e.idCredit = c.idCredit " +
                " AND e.dateEcheance = (SELECT MIN(e2.dateEcheance) FROM echeance e2 WHERE e2.idCredit = c.idCredit) " +
                "LEFT JOIN retard r ON r.idEcheance = e.idEcheance " +
                "WHERE u.id_user = ? " +
                "ORDER BY c.idCredit DESC " +
                "LIMIT ?";

        List<CreditCardRow> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getInstance().getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idCredit = rs.getInt(1);
                    double montant = rs.getDouble(2);
                    double taux = rs.getDouble(3);
                    int duree = rs.getInt(4);
                    LocalDate dateDemande = rs.getDate(5).toLocalDate();
                    String dossierStatut = rs.getString(6);

                    Integer numDossierObj;
                    int numDossier = rs.getInt(7);
                    if (rs.wasNull()) {
                        numDossierObj = null;
                    } else {
                        numDossierObj = numDossier;
                    }

                    String nom = rs.getString(8);
                    String prenom = rs.getString(9);
                    String email = rs.getString(10);
                    double revenu = rs.getDouble(11);
                    double penalite = rs.getDouble(12);

                    double mensualite = Credit.calculerMensualite(montant, taux, duree);
                    double totalAPayer = (mensualite * duree) + penalite;

                    out.add(new CreditCardRow(idCredit, montant, taux, duree, dateDemande, dossierStatut, numDossierObj,
                            nom, prenom, email, revenu, penalite, totalAPayer));
                }
            }
        }
        return out;
    }

    public List<CreditCardRow> listCredits(int limit) throws SQLException {
        // ... (existing sql modified to use users table)
        String sql = "SELECT c.idCredit, c.montant, c.tauxInteret, c.duree, " +
                " d.dateDemande, d.statut, d.num_dossier, " +
                " u.first_name, u.last_name, u.email, u.revenu, " +
                " COALESCE(r.penalite, 0) AS penalite " +
                "FROM credits c " +
                "JOIN dossier_client d ON d.idDossier = c.idDossier " +
                "JOIN users u ON u.id_user = d.id_user " +
                "LEFT JOIN echeance e ON e.idCredit = c.idCredit " +
                " AND e.dateEcheance = (SELECT MIN(e2.dateEcheance) FROM echeance e2 WHERE e2.idCredit = c.idCredit) " +
                "LEFT JOIN retard r ON r.idEcheance = e.idEcheance " +
                "ORDER BY c.idCredit DESC " +
                "LIMIT ?";

        List<CreditCardRow> out = new ArrayList<>();
        try (Connection conn = DatabaseConnection.getInstance().getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, Math.max(1, limit));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int idCredit = rs.getInt(1);
                    double montant = rs.getDouble(2);
                    double taux = rs.getDouble(3);
                    int duree = rs.getInt(4);
                    LocalDate dateDemande = rs.getDate(5).toLocalDate();
                    String dossierStatut = rs.getString(6);

                    Integer numDossierObj;
                    int numDossier = rs.getInt(7);
                    if (rs.wasNull()) {
                        numDossierObj = null;
                    } else {
                        numDossierObj = numDossier;
                    }

                    String nom = rs.getString(8);
                    String prenom = rs.getString(9);
                    String email = rs.getString(10);
                    double revenu = rs.getDouble(11);
                    double penalite = rs.getDouble(12);

                    double mensualite = Credit.calculerMensualite(montant, taux, duree);
                    double totalAPayer = (mensualite * duree) + penalite;

                    out.add(new CreditCardRow(idCredit, montant, taux, duree, dateDemande, dossierStatut, numDossierObj,
                            nom, prenom, email, revenu, penalite, totalAPayer));
                }
            }
        }
        return out;
    }

    public int countCredits() throws SQLException {
        return count("SELECT COUNT(*) FROM credits");
    }

    public int countDossiers() throws SQLException {
        return count("SELECT COUNT(*) FROM dossier_client");
    }

    public int countUtilisateurs() throws SQLException {
        return count("SELECT COUNT(*) FROM users");
    }

    private int count(String sql) throws SQLException {
        try (Connection conn = DatabaseConnection.getInstance().getConnection(); Statement st = conn.createStatement(); ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
            return 0;
        }
    }
}
