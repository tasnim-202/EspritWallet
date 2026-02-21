package com.espritwallet.model;

import java.time.LocalDate;

/** Data transfer object for creating User + DossierClient + Credit (+ optional Echeance/Paiement/Retard). */
public record CreditApplication(
        String nom,
        String prenom,
        String email,
        double revenu,
        Integer numDossier,
        String dossierStatut,
        LocalDate dateDemande,
        double montant,
        double tauxInteret,
        int duree,

        // Optional fields
        LocalDate premiereEcheanceDate,
        String echeanceStatut,
        LocalDate paiementDate,
        Double paiementMontant,
        String paiementMode,
        Integer nbJoursRetard,
        Double penalite
) {
    public CreditApplication(
            String nom,
            String prenom,
            String email,
            double revenu,
            Integer numDossier,
            String dossierStatut,
            LocalDate dateDemande,
            double montant,
            double tauxInteret,
            int duree
    ) {
        this(
                nom,
                prenom,
                email,
                revenu,
                numDossier,
                dossierStatut,
                dateDemande,
                montant,
                tauxInteret,
                duree,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }
}
