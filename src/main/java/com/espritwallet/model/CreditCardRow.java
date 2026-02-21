package com.espritwallet.model;

import java.time.LocalDate;

/** Ligne de synthèse pour affichage en cards. */
public record CreditCardRow(
        Integer idCredit,
        Double montant,
        Double tauxInteret,
        Integer duree,
        LocalDate dateDemande,
        String dossierStatut,
        Integer numDossier,
        String nom,
        String prenom,
        String email,
        Double revenu,
        Double penalite,
        Double totalAPayer
) {
}
