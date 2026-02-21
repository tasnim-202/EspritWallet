package com.espritwallet.dao;

import com.espritwallet.utils.DatabaseConnection;
import java.sql.*;

public final class CreditEditDAO {

    public void update(CreditUpdateCommand cmd) throws SQLException {
        try (Connection c = DatabaseConnection.getInstance().getConnection()) {
            c.setAutoCommit(false);
            try {
                // 1. Check user/dossier IDs for this credit
                int idDossier = -1;
                int idUser = -1;

                try (PreparedStatement ps = c.prepareStatement("SELECT idDossier FROM credits WHERE idCredit = ?")) {
                    ps.setInt(1, cmd.idCredit());
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) idDossier = rs.getInt(1);
                        else throw new SQLException("Crédit introuvable: " + cmd.idCredit());
                    }
                }

                if (idDossier > 0) {
                    try (PreparedStatement ps = c.prepareStatement("SELECT id_user FROM dossier_client WHERE idDossier = ?")) {
                        ps.setInt(1, idDossier);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (rs.next()) idUser = rs.getInt(1);
                        }
                    }
                }

                // 2. Update User (table: users)
                if (idUser > 0) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE users SET last_name=?, first_name=?, email=?, revenu=? WHERE id_user=?")) {
                        ps.setString(1, cmd.nom());
                        ps.setString(2, cmd.prenom());
                        ps.setString(3, cmd.email());
                        ps.setDouble(4, cmd.revenu());
                        ps.setInt(5, idUser);
                        ps.executeUpdate();
                    }
                }

                // 3. Update Dossier
                if (idDossier > 0) {
                    // Check duplicate num_dossier if changed
                    if (cmd.numDossier() != null) {
                        try (PreparedStatement ps = c.prepareStatement(
                                "SELECT 1 FROM dossier_client WHERE num_dossier = ? AND idDossier <> ?")) {
                            ps.setInt(1, cmd.numDossier());
                            ps.setInt(2, idDossier);
                            try (ResultSet rs = ps.executeQuery()) {
                                if (rs.next()) {
                                    throw new SQLException("Num dossier " + cmd.numDossier() + " déjà utilisé.");
                                }
                            }
                        }
                    }

                    try (PreparedStatement ps = c.prepareStatement(
                            "UPDATE dossier_client SET statut=?, num_dossier=? WHERE idDossier=?")) {
                        ps.setString(1, cmd.dossierStatut());
                        if (cmd.numDossier() == null) ps.setNull(2, Types.INTEGER);
                        else ps.setInt(2, cmd.numDossier());
                        ps.setInt(3, idDossier);
                        ps.executeUpdate();
                    }
                }

                // 4. Update Credit
                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE credits SET montant=?, tauxInteret=?, duree=? WHERE idCredit=?")) {
                    ps.setDouble(1, cmd.montant());
                    ps.setDouble(2, cmd.taux());
                    ps.setInt(3, cmd.duree());
                    ps.setInt(4, cmd.idCredit());
                    ps.executeUpdate();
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
}
