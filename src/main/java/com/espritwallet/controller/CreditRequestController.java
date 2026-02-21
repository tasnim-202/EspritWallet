package com.espritwallet.controller;

import com.espritwallet.dao.CreditApplicationDAO;
import com.espritwallet.model.Credit;
import com.espritwallet.model.CreditApplication;
import com.espritwallet.model.User;
import com.espritwallet.utils.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.util.regex.Pattern;

public class CreditRequestController {

    @FXML private TextField nomField;
    @FXML private TextField prenomField;
    @FXML private TextField emailField;
    @FXML private TextField revenuField;

    @FXML private TextField numDossierField;
    @FXML private TextField montantField;
    @FXML private TextField tauxField;
    @FXML private TextField dureeField;
    @FXML private ComboBox<String> dossierStatutCombo;

    @FXML private DatePicker dateEcheancePicker;
    @FXML private ComboBox<String> statutEcheanceCombo;

    @FXML private DatePicker paiementDatePicker;
    @FXML private TextField paiementMontantField;
    @FXML private ComboBox<String> modePaiementCombo;

    @FXML private TextField retardNbJoursField;

    @FXML private Label simulationLabel;
    @FXML private Label errorLabel;

    private Runnable onSaveCallback;
    private final CreditApplicationDAO creditApplicationDao = new CreditApplicationDAO();

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@(.+)$");

    @FXML
    public void initialize() {
        // Pre-fill fields if user is logged in
        User user = SessionManager.getCurrentUser();
        if (user != null) {
            nomField.setText(user.getLastName());
            prenomField.setText(user.getFirstName());
            emailField.setText(user.getEmail());
            if (user.getRevenu() > 0) {
                revenuField.setText(String.valueOf(user.getRevenu()));
            }
        }

        // Populate ComboBoxes
        dossierStatutCombo.getItems().addAll("En analyse", "Approuvé", "Rejeté");
        dossierStatutCombo.getSelectionModel().selectFirst();

        statutEcheanceCombo.getItems().addAll("Submitted", "Paid", "Overdue");
        statutEcheanceCombo.getSelectionModel().selectFirst();

        modePaiementCombo.getItems().addAll("Espèces", "Virement", "Chèque", "Carte");
        modePaiementCombo.getSelectionModel().selectFirst();

        // Add listeners for real-time simulation
        montantField.textProperty().addListener((obs, old, newVal) -> updateSimulation());
        tauxField.textProperty().addListener((obs, old, newVal) -> updateSimulation());
        dureeField.textProperty().addListener((obs, old, newVal) -> updateSimulation());
    }

    public void setOnSave(Runnable callback) {
        this.onSaveCallback = callback;
    }

    private void updateSimulation() {
        try {
            double montant = Double.parseDouble(montantField.getText());
            double taux = Double.parseDouble(tauxField.getText());
            int duree = Integer.parseInt(dureeField.getText());
            
            double mensualite = Credit.calculerMensualite(montant, taux, duree);
            simulationLabel.setText(String.format("%.2f TND / mois", mensualite));
        } catch (NumberFormatException e) {
            simulationLabel.setText("---");
        }
    }

    @FXML
    private void handleSubmit() {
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

            // Debt Ratio Check (40% max)
            double mensualite = Credit.calculerMensualite(montant, taux, duree);
            if (mensualite > (revenu * 0.4)) {
                throw new Exception("Ratio d'endettement trop élevé (> 40%). Mensualité max autorisée: " + String.format("%.2f", revenu * 0.4));
            }

            // Optional Fields
            LocalDate firstEch = dateEcheancePicker.getValue();
            String echStatut = statutEcheanceCombo.getValue();
            
            LocalDate payDate = paiementDatePicker.getValue();
            Double payAmount = tDouble(paiementMontantField.getText());
            String payMode = modePaiementCombo.getValue();
            
            Integer retard = tInt(retardNbJoursField.getText());

            CreditApplication app = new CreditApplication(
                    nom, prenom, email, revenu,
                    numDossier, dossierStatutCombo.getValue(), LocalDate.now(),
                    montant, taux, duree,
                    firstEch, echStatut, payDate, payAmount, payMode, retard, null
            );

            User currentUser = SessionManager.getCurrentUser();
            if (currentUser == null) throw new Exception("Session utilisateur invalide.");

            creditApplicationDao.insert(app, currentUser);

            if (onSaveCallback != null) {
                onSaveCallback.run();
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

    private Double tDouble(String s) {
        try { return Double.parseDouble(s.replace(",", ".")); } catch (Exception e) { return null; }
    }

    private Integer tInt(String s) {
        try { return Integer.parseInt(s); } catch (Exception e) { return null; }
    }

    @FXML
    private void handleCancel() {
        close();
    }

    private void close() {
        Stage stage = (Stage) nomField.getScene().getWindow();
        stage.close();
    }
}
