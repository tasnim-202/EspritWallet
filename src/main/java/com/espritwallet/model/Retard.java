package com.espritwallet.model;

import java.util.Objects;

/**
 * Retard model – represents a row in the 'retard' table.
 */
public final class Retard {
    private Integer idRetard;
    private Integer idEcheance;
    private int nbJoursRetard;
    private double penalite;

    public Retard() {}

    public Retard(Integer idRetard, Integer idEcheance, int nbJoursRetard, double penalite) {
        this.idRetard = idRetard;
        this.idEcheance = idEcheance;
        this.nbJoursRetard = nbJoursRetard;
        this.penalite = penalite;
    }

    public Retard(Integer idEcheance, int nbJoursRetard, double penalite) {
        this(null, idEcheance, nbJoursRetard, penalite);
    }

    public Integer getIdRetard() { return idRetard; }
    public void setIdRetard(Integer idRetard) { this.idRetard = idRetard; }

    public Integer getIdEcheance() { return idEcheance; }
    public void setIdEcheance(Integer idEcheance) { this.idEcheance = idEcheance; }

    public int getNbJoursRetard() { return nbJoursRetard; }
    public void setNbJoursRetard(int nbJoursRetard) { this.nbJoursRetard = nbJoursRetard; }

    public double getPenalite() { return penalite; }
    public void setPenalite(double penalite) { this.penalite = penalite; }

    public double calculerPenalite() { return penalite; }

    public static double calculerPenalite(double montantDu, int nbJoursRetard, double tauxJournalierPct) {
        if (montantDu < 0) throw new IllegalArgumentException("montantDu doit être >= 0");
        if (nbJoursRetard < 0) throw new IllegalArgumentException("nbJoursRetard doit être >= 0");
        if (tauxJournalierPct < 0) throw new IllegalArgumentException("tauxJournalierPct doit être >= 0");
        return montantDu * (tauxJournalierPct / 100.0) * nbJoursRetard;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Retard retard)) return false;
        return Objects.equals(idRetard, retard.idRetard);
    }

    @Override
    public int hashCode() { return Objects.hash(idRetard); }
}
