package com.espritwallet.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Echeance model – represents a row in the 'echeance' table.
 */
public final class Echeance {
    private Integer idEcheance;
    private int idCredit;
    private LocalDate dateEcheance;
    private double montantDu;
    private String statut;

    public Echeance() {}

    public Echeance(Integer idEcheance, int idCredit, LocalDate dateEcheance, double montantDu, String statut) {
        this.idEcheance = idEcheance;
        this.idCredit = idCredit;
        this.dateEcheance = dateEcheance;
        this.montantDu = montantDu;
        this.statut = statut;
    }

    public Echeance(int idCredit, LocalDate dateEcheance, double montantDu, String statut) {
        this(null, idCredit, dateEcheance, montantDu, statut);
    }

    public Integer getIdEcheance() { return idEcheance; }
    public void setIdEcheance(Integer idEcheance) { this.idEcheance = idEcheance; }

    public int getIdCredit() { return idCredit; }
    public void setIdCredit(int idCredit) { this.idCredit = idCredit; }

    public LocalDate getDateEcheance() { return dateEcheance; }
    public void setDateEcheance(LocalDate dateEcheance) { this.dateEcheance = dateEcheance; }

    public double getMontantDu() { return montantDu; }
    public void setMontantDu(double montantDu) { this.montantDu = montantDu; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public boolean verifierPaiement(Paiement paiement) {
        if (paiement == null) return false;
        return Objects.equals(paiement.getIdEcheance(), idEcheance) && paiement.getMontantPaye() >= montantDu;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Echeance echeance)) return false;
        return Objects.equals(idEcheance, echeance.idEcheance);
    }

    @Override
    public int hashCode() { return Objects.hash(idEcheance); }
}
