package com.espritwallet.dao;

/**
 * Commande pour modifier un crédit (et infos associées).
 */
public record CreditUpdateCommand(
        int idCredit,
        double montant,
        double taux,
        int duree,

        Integer numDossier,
        String dossierStatut,

        String nom,
        String prenom,
        String email,
        double revenu
) {}
