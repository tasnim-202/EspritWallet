package com.espritwallet.model;

import java.time.LocalDateTime;

/**
 * ConfirmationCheque model – represents a row in the 'cheque_confirmations' table.
 */
public class ConfirmationCheque {
    public enum MethodeConfirmation {
        SMS, EMAIL, AUTHENTICATOR
    }

    public enum Statut {
        EN_ATTENTE, CONFIRME, EXPIRE, ECHOUE
    }

    private int id;
    private int chequeId;
    private String codeConfirmation;
    private MethodeConfirmation methodeConfirmation;
    private int tentatives;
    private LocalDateTime dateEnvoi;
    private LocalDateTime dateConfirmation;
    private String ipAddress;
    private Statut statut;

    public ConfirmationCheque() {
        this.statut = Statut.EN_ATTENTE;
        this.tentatives = 0;
        this.methodeConfirmation = MethodeConfirmation.EMAIL;
    }

    public ConfirmationCheque(int chequeId, String codeConfirmation, MethodeConfirmation methodeConfirmation,
                              String ipAddress) {
        this.chequeId = chequeId;
        this.codeConfirmation = codeConfirmation;
        this.methodeConfirmation = methodeConfirmation;
        this.ipAddress = ipAddress;
        this.statut = Statut.EN_ATTENTE;
        this.tentatives = 0;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getChequeId() { return chequeId; }
    public void setChequeId(int chequeId) { this.chequeId = chequeId; }

    public String getCodeConfirmation() { return codeConfirmation; }
    public void setCodeConfirmation(String codeConfirmation) { this.codeConfirmation = codeConfirmation; }

    public MethodeConfirmation getMethodeConfirmation() { return methodeConfirmation; }
    public void setMethodeConfirmation(MethodeConfirmation methodeConfirmation) { this.methodeConfirmation = methodeConfirmation; }

    public int getTentatives() { return tentatives; }
    public void setTentatives(int tentatives) { this.tentatives = tentatives; }

    public LocalDateTime getDateEnvoi() { return dateEnvoi; }
    public void setDateEnvoi(LocalDateTime dateEnvoi) { this.dateEnvoi = dateEnvoi; }

    public LocalDateTime getDateConfirmation() { return dateConfirmation; }
    public void setDateConfirmation(LocalDateTime dateConfirmation) { this.dateConfirmation = dateConfirmation; }

    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }

    public Statut getStatut() { return statut; }
    public void setStatut(Statut statut) { this.statut = statut; }

    @Override
    public String toString() {
        return "Confirmation - Code: " + codeConfirmation + " - Statut: " + statut;
    }
}
