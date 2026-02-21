package com.espritwallet.dao;

import com.espritwallet.utils.DatabaseConnection;
import java.sql.*;

/**
 * Suppression d'un crédit (et nettoyage du dossier + utilisateur si nécessaire).
 */
public final class CreditDeleteDAO {

    public void deleteByCreditId(int idCredit) throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            c.setAutoCommit(false);
            try {
                int idDossier = findIdDossierByCredit(c, idCredit);
                int idUser = findIdUserByDossier(c, idDossier);

                // 0) supprimer ce qui dépend du crédit (échéance/paiement/retard)
                deleteDependentsForCredit(c, idCredit);

                // 1) supprimer le crédit
                int affected;
                try (PreparedStatement ps = c.prepareStatement("DELETE FROM credits WHERE idCredit = ?")) {
                    ps.setInt(1, idCredit);
                    affected = ps.executeUpdate();
                }
                if (affected == 0) {
                    throw new SQLException("Aucune ligne supprimée. Crédit introuvable: idCredit=" + idCredit);
                }

                // 2) si le dossier n'a plus de crédits -> le supprimer
                if (idDossier > 0 && !hasAnyCreditsForDossier(c, idDossier)) {
                    try (PreparedStatement ps = c.prepareStatement("DELETE FROM dossier_client WHERE idDossier = ?")) {
                        ps.setInt(1, idDossier);
                        ps.executeUpdate();
                    }
                }

                // 3) si l'utilisateur n'a plus de dossiers -> le supprimer
                if (idUser > 0 && !hasAnyDossiersForUser(c, idUser)) {
                    try (PreparedStatement ps = c.prepareStatement("DELETE FROM utilisateur WHERE idUser = ?")) {
                        ps.setInt(1, idUser);
                        ps.executeUpdate();
                    }
                }

                // 4) réinitialiser AUTO_INCREMENT uniquement si table vide
                reseedAutoIncrementIfEmpty(c, "credits");
                reseedAutoIncrementIfEmpty(c, "dossier_client");
                reseedAutoIncrementIfEmpty(c, "utilisateur");

                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            } finally {
                c.setAutoCommit(true);
            }
        }
    }

    private void deleteDependentsForCredit(Connection c, int idCredit) throws SQLException {
        // Retard -> Paiement dépend d'Echeance, donc on supprime dans l'ordre
        try (PreparedStatement ps = c.prepareStatement(
                "DELETE r FROM retard r JOIN echeance e ON e.idEcheance = r.idEcheance WHERE e.idCredit = ?")) {
            ps.setInt(1, idCredit);
            ps.executeUpdate();
        }

        try (PreparedStatement ps = c.prepareStatement(
                "DELETE p FROM paiement p JOIN echeance e ON e.idEcheance = p.idEcheance WHERE e.idCredit = ?")) {
            ps.setInt(1, idCredit);
            ps.executeUpdate();
        }

        try (PreparedStatement ps = c.prepareStatement("DELETE FROM echeance WHERE idCredit = ?")) {
            ps.setInt(1, idCredit);
            ps.executeUpdate();
        }
    }

    private void reseedAutoIncrementIfEmpty(Connection c, String table) throws SQLException {
        try (Statement st = c.createStatement(); ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM " + table)) {
            rs.next();
            int count = rs.getInt(1);
            if (count == 0) {
                st.execute("ALTER TABLE " + table + " AUTO_INCREMENT = 1");
            }
        }
    }

    private int findIdDossierByCredit(Connection c, int idCredit) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT idDossier FROM credits WHERE idCredit = ?")) {
            ps.setInt(1, idCredit);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        // Instead of throwing exception immediately, check if it was perhaps already deleted or error?
        // But logic says we need to find it to potentially delete it.
        // If not found, maybe just return -1?
        // But if the credit exists, the dossier reference SHOULD exist unless DB constraints are broken.
        // We will stick to original logic.
        throw new SQLException("Crédit introuvable ou orphelin (pas de dossier): idCredit=" + idCredit);
    }

    private int findIdUserByDossier(Connection c, int idDossier) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT idUser FROM dossier_client WHERE idDossier = ?")) {
            ps.setInt(1, idDossier);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        throw new SQLException("Dossier introuvable: idDossier=" + idDossier);
    }

    private boolean hasAnyCreditsForDossier(Connection c, int idDossier) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM credits WHERE idDossier = ? LIMIT 1")) {
            ps.setInt(1, idDossier);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean hasAnyDossiersForUser(Connection c, int idUser) throws SQLException {
        try (PreparedStatement ps = c.prepareStatement("SELECT 1 FROM dossier_client WHERE idUser = ? LIMIT 1")) {
            ps.setInt(1, idUser);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }
}
