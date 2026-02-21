package com.espritwallet.model;

import java.time.LocalDate;
import java.util.Objects;

/**
 * DossierClient model – represents a row in the 'dossier_client' table.
 */
public final class DossierClient {
    private Integer idDossier;
    private Integer numDossier;
    private int idUser;
    private String statut;
    private LocalDate dateDemande;

    public DossierClient() {}

    public DossierClient(Integer idDossier, Integer numDossier, int idUser, String statut, LocalDate dateDemande) {
        this.idDossier = idDossier;
        this.numDossier = numDossier;
        this.idUser = idUser;
        this.statut = statut;
        this.dateDemande = dateDemande;
    }

    public DossierClient(Integer numDossier, int idUser, String statut, LocalDate dateDemande) {
        this(null, numDossier, idUser, statut, dateDemande);
    }

    public Integer getIdDossier() { return idDossier; }
    public void setIdDossier(Integer idDossier) { this.idDossier = idDossier; }

    public Integer getNumDossier() { return numDossier; }
    public void setNumDossier(Integer numDossier) { this.numDossier = numDossier; }

    public int getIdUser() { return idUser; }
    public void setIdUser(int idUser) { this.idUser = idUser; }

    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }

    public LocalDate getDateDemande() { return dateDemande; }
    public void setDateDemande(LocalDate dateDemande) { this.dateDemande = dateDemande; }

    public boolean analyser(User u, Credit credit) {
        return u.analyserDossier(credit.getAmount().doubleValue(), credit.getInterestRate().doubleValue(), credit.getDurationMonths());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DossierClient that)) return false;
        return Objects.equals(idDossier, that.idDossier);
    }

    @Override
    public int hashCode() { return Objects.hash(idDossier); }
}
