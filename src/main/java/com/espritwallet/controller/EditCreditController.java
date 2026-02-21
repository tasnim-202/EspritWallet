package com.espritwallet.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;
import com.espritwallet.dao.CreditUpdateCommand;
import com.espritwallet.dao.CreditEditDAO;
import com.espritwallet.model.CreditCardRow;

import java.util.regex.Pattern;

public class EditCreditController {

    @FXML private TextField nomField;
    @FXML private TextField prenomField;
    @FXML private TextField emailField;
    @FXML private TextField revenuField;

    @FXML private TextField numDossierField;
    @FXML private ComboBox<String> dossierStatutCombo;

    @FXML private TextField montantField;
    @FXML private TextField tauxField;
    @FXML private TextField dureeField;

    @FXML private Label errorLabel;

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");
    private final CreditEditDAO dao = new CreditEditDAO();

    private CreditCardRow row;
    private Runnable onSaved;

    public void init(CreditCardRow row, Runnable onSaved) {
        this.row = row;
        this.onSaved = onSaved;

        nomField.setText(row.nom());
        prenomField.setText(row.prenom());
        emailField.setText(row.email());
        revenuField.setText(String.valueOf(row.revenu()));

        numDossierField.setText(row.numDossier() == null ? "" : String.valueOf(row.numDossier()));

        dossierStatutCombo.getItems().setAll("En analyse", "Approuvé", "Rejeté");
        dossierStatutCombo.getSelectionModel().select(row.dossierStatut());
        if (dossierStatutCombo.getSelectionModel().isEmpty()) {
            dossierStatutCombo.getSelectionModel().selectFirst();
        }

        montantField.setText(String.valueOf(row.montant()));
        tauxField.setText(String.valueOf(row.tauxInteret()));
        dureeField.setText(String.valueOf(row.duree()));

        errorLabel.setVisible(false);
    }

    @FXML
    private void onCancel() {
        close();
    }

    @FXML
    private void onSave() {
        errorLabel.setVisible(false);
        try {
            // Strict Validation
            String nom = validateString(nomField.getText(), "Nom");
            String prenom = validateString(prenomField.getText(), "Prénom");
            String email = validateEmail(emailField.getText());
            double revenu = validateDouble(revenuField.getText(), "Revenu", 0);
            
            String numDossierStr = numDossierField.getText();
            Integer numDossier = (numDossierStr == null || numDossierStr.isBlank()) ? null : (int)validateDouble(numDossierStr, "Num dossier", 0);

            double montant = validateDouble(montantField.getText(), "Montant", 0);
            double taux = validateDouble(tauxField.getText(), "Taux", -0.01);
            int duree = (int)validateDouble(dureeField.getText(), "Durée", 0);

            CreditUpdateCommand cmd = new CreditUpdateCommand(
                    row.idCredit(),
                    montant,
                    taux,
                    duree,
                    numDossier,
                    dossierStatutCombo.getValue(),
                    nom,
                    prenom,
                    email,
                    revenu
            );

            dao.update(cmd);

            if (onSaved != null) {
                onSaved.run();
            }
            close();

        } catch (Exception e) {
            errorLabel.setText(e.getMessage());
            errorLabel.setVisible(true);
        }
    }

    private String validateString(String val, String name) throws Exception {
        if (val == null || val.trim().length() < 2) throw new Exception(name + " est trop court.");
        return val.trim();
    }

    private String validateEmail(String email) throws Exception {
        if (email == null || !EMAIL_PATTERN.matcher(email).matches()) throw new Exception("Email invalide.");
        return email.trim();
    }

    private double validateDouble(String val, String name, double min) throws Exception {
        try {
            double d = Double.parseDouble(val.replace(",", "."));
            if (d <= min) throw new Exception(name + " doit être supérieur à " + min);
            return d;
        } catch (NumberFormatException e) {
            throw new Exception(name + " doit être un nombre valide.");
        }
    }

    private void close() {
        Stage st = (Stage) nomField.getScene().getWindow();
        st.close();
    }
}
