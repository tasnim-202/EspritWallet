package com.espritwallet.dao;

import com.espritwallet.model.Credit;
import com.espritwallet.model.CreditApplication;
import com.espritwallet.model.Retard;
import com.espritwallet.model.User;
import com.espritwallet.utils.DatabaseConnection;

import java.sql.*;
import java.time.LocalDate;

/**
 * Handles insertion of a new credit application:
 * 1. Update User revenue (if changed)
 * 2. Create DossierClient
 * 3. Create Credit
 * 4. Generate Echeances
 */
public final class CreditApplicationDAO {

    private static final double TAUX_JOURNALIER_PENALITE_PCT = 0.1;

    public void insert(CreditApplication app, User currentUser) throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            c.setAutoCommit(false);
            try {
                if (app.numDossier() != null && dossierNumberExists(c, app.numDossier())) {
                    throw new SQLException("Num dossier déjà utilisé: " + app.numDossier());
                }

                // Update User Revenue if different
                updateUserRevenue(c, currentUser.getId(), app.revenu());

                int idDossier = insertDossierClient(c, currentUser.getId(), app);
                int idCredit = insertCredit(c, idDossier, app);

                // Generate Installments
                int firstEcheanceId = insertEcheances(c, idCredit, app);

                // Optional Payment / Delay simulation
                if (firstEcheanceId > 0) {
                    insertOptionalPaiementAndRetard(c, firstEcheanceId, app);
                }

                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    private boolean dossierNumberExists(Connection c, int numDossier) throws SQLException {
        String sql = "SELECT 1 FROM dossier_client WHERE num_dossier = ? LIMIT 1";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, numDossier);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void updateUserRevenue(Connection c, int userId, double revenu) throws SQLException {
        String sql = "UPDATE users SET revenu = ? WHERE id_user = ?";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDouble(1, revenu);
            ps.setInt(2, userId);
            ps.executeUpdate();
        }
    }

    private int insertDossierClient(Connection c, int idUser, CreditApplication app) throws SQLException {
        String sql = "INSERT INTO dossier_client(num_dossier, id_user, statut, dateDemande) VALUES (?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (app.numDossier() == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setInt(1, app.numDossier());
            }
            ps.setInt(2, idUser);
            ps.setString(3, app.dossierStatut());
            ps.setDate(4, Date.valueOf(app.dateDemande()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Impossible de récupérer idDossier");
    }

    private int insertCredit(Connection c, int idDossier, CreditApplication app) throws SQLException {
        String sql = "INSERT INTO credits(idDossier, montant, tauxInteret, duree) VALUES (?,?,?,?)";
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, idDossier);
            ps.setDouble(2, app.montant());
            ps.setDouble(3, app.tauxInteret());
            ps.setInt(4, app.duree());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    return keys.getInt(1);
                }
            }
        }
        throw new SQLException("Impossible de récupérer idCredit");
    }

    private int insertEcheances(Connection c, int idCredit, CreditApplication app) throws SQLException {
        LocalDate start = app.premiereEcheanceDate() == null ? LocalDate.now().plusMonths(1) : app.premiereEcheanceDate();
        String statut = (app.echeanceStatut() == null || app.echeanceStatut().isBlank()) ? "Submitted" : app.echeanceStatut();

        double mensualite = Credit.calculerMensualite(app.montant(), app.tauxInteret(), app.duree());

        String sql = "INSERT INTO echeance(idCredit, dateEcheance, montantDu, statut) VALUES (?,?,?,?)";
        int firstId = -1;
        try (PreparedStatement ps = c.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            for (int i = 0; i < app.duree(); i++) {
                LocalDate date = start.plusMonths(i);
                ps.setInt(1, idCredit);
                ps.setDate(2, Date.valueOf(date));
                ps.setDouble(3, mensualite);
                ps.setString(4, statut);
                ps.executeUpdate();

                if (i == 0) {
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (keys.next()) {
                            firstId = keys.getInt(1);
                        }
                    }
                }
            }
        }
        return firstId;
    }

    private void insertOptionalPaiementAndRetard(Connection c, int idEcheance, CreditApplication app) throws SQLException {
        if (app.paiementDate() != null && app.paiementMontant() != null) {
            String mode = app.paiementMode();
            if (mode == null || mode.isBlank()) {
                mode = "Virement";
            }
            String sql = "INSERT INTO paiement(idEcheance, datePaiement, montantPaye, modePaiement) VALUES (?,?,?,?)";
            try (PreparedStatement ps = c.prepareStatement(sql)) {
                ps.setInt(1, idEcheance);
                ps.setDate(2, Date.valueOf(app.paiementDate()));
                ps.setDouble(3, app.paiementMontant());
                ps.setString(4, mode);
                ps.executeUpdate();
            }
        }

        if (app.nbJoursRetard() != null) {
            double montantDu;
            try (PreparedStatement ps = c.prepareStatement("SELECT montantDu FROM echeance WHERE idEcheance = ?")) {
                ps.setInt(1, idEcheance);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) throw new SQLException("Echéance introuvable: idEcheance=" + idEcheance);
                    montantDu = rs.getDouble(1);
                }
            }

            int nb = app.nbJoursRetard();
            double pen = Retard.calculerPenalite(montantDu, nb, TAUX_JOURNALIER_PENALITE_PCT);

            new RetardDAO().upsertByEcheanceId(c, idEcheance, nb, pen);
        }
    }
}
