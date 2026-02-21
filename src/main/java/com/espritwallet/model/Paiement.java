package com.espritwallet.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * Paiement model – represents a row in the 'paiement' table.
 */
public final class Paiement {
    private Integer idPaiement;
    private Integer idEcheance;
    private LocalDate datePaiement;
    private double montantPaye;
    private String modePaiement;

    public Paiement() {}

    public Paiement(Integer idPaiement, Integer idEcheance, LocalDate datePaiement, double montantPaye, String modePaiement) {
        this.idPaiement = idPaiement;
        this.idEcheance = idEcheance;
        this.datePaiement = datePaiement;
        this.montantPaye = montantPaye;
        this.modePaiement = modePaiement;
    }

    public Paiement(Integer idEcheance, LocalDate datePaiement, double montantPaye, String modePaiement) {
        this(null, idEcheance, datePaiement, montantPaye, modePaiement);
    }

    public Integer getIdPaiement() { return idPaiement; }
    public void setIdPaiement(Integer idPaiement) { this.idPaiement = idPaiement; }

    public Integer getIdEcheance() { return idEcheance; }
    public void setIdEcheance(Integer idEcheance) { this.idEcheance = idEcheance; }

    public LocalDate getDatePaiement() { return datePaiement; }
    public void setDatePaiement(LocalDate datePaiement) { this.datePaiement = datePaiement; }

    public double getMontantPaye() { return montantPaye; }
    public void setMontantPaye(double montantPaye) { this.montantPaye = montantPaye; }

    public String getModePaiement() { return modePaiement; }
    public void setModePaiement(String modePaiement) { this.modePaiement = modePaiement; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Paiement paiement)) return false;
        return Objects.equals(idPaiement, paiement.idPaiement);
    }

    @Override
    public int hashCode() { return Objects.hash(idPaiement); }
}
