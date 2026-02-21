package com.espritwallet.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * ChequeNumerique model – represents a row in the 'cheques' table.
 */
public class ChequeNumerique {
    public enum Statut {
        BROUILLON, EN_ATTENTE, CONFIRME, ENCAISSE, ANNULE
    }

    private int id;
    private String numeroCheque;
    private double montant;
    private String devise;
    private LocalDate dateEmission;
    private LocalDate dateEcheance;
    private String beneficiairenom;
    private String beneficiaireCompte;
    private int emetteurId;
    private Statut statut;
    private String signatureNumerique;
    private LocalDateTime dateCreation;
    private LocalDateTime dateModification;

    public ChequeNumerique() {
        this.statut = Statut.BROUILLON;
    }

    public ChequeNumerique(String numeroCheque, double montant, String devise, LocalDate dateEmission,
                           LocalDate dateEcheance, String beneficiairenom, String beneficiaireCompte,
                           int emetteurId) {
        this.numeroCheque = numeroCheque;
        this.montant = montant;
        this.devise = devise;
        this.dateEmission = dateEmission;
        this.dateEcheance = dateEcheance;
        this.beneficiairenom = beneficiairenom;
        this.beneficiaireCompte = beneficiaireCompte;
        this.emetteurId = emetteurId;
        this.statut = Statut.BROUILLON;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getNumeroCheque() { return numeroCheque; }
    public void setNumeroCheque(String numeroCheque) { this.numeroCheque = numeroCheque; }

    public double getMontant() { return montant; }
    public void setMontant(double montant) { this.montant = montant; }

    public String getDevise() { return devise; }
    public void setDevise(String devise) { this.devise = devise; }

    public LocalDate getDateEmission() { return dateEmission; }
    public void setDateEmission(LocalDate dateEmission) { this.dateEmission = dateEmission; }

    public LocalDate getDateEcheance() { return dateEcheance; }
    public void setDateEcheance(LocalDate dateEcheance) { this.dateEcheance = dateEcheance; }

    public String getBeneficiairenom() { return beneficiairenom; }
    public void setBeneficiairenom(String beneficiairenom) { this.beneficiairenom = beneficiairenom; }

    public String getBeneficiaireCompte() { return beneficiaireCompte; }
    public void setBeneficiaireCompte(String beneficiaireCompte) { this.beneficiaireCompte = beneficiaireCompte; }

    public int getEmetteurId() { return emetteurId; }
    public void setEmetteurId(int emetteurId) { this.emetteurId = emetteurId; }

    public Statut getStatut() { return statut; }
    public void setStatut(Statut statut) { this.statut = statut; }

    public String getSignatureNumerique() { return signatureNumerique; }
    public void setSignatureNumerique(String signatureNumerique) { this.signatureNumerique = signatureNumerique; }

    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }

    public LocalDateTime getDateModification() { return dateModification; }
    public void setDateModification(LocalDateTime dateModification) { this.dateModification = dateModification; }

    @Override
    public String toString() {
        return numeroCheque + " - " + montant + " " + devise + " - " + statut;
    }
}
