package com.espritwallet.controller;

import com.espritwallet.model.Card;
import com.espritwallet.model.User;
import com.espritwallet.service.CardService;
import com.espritwallet.utils.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.util.function.Consumer;

public class CardFormController {

    @FXML private TextField nameField;
    @FXML private ComboBox<String> typeCombo;
    @FXML private TextField limitField;
    @FXML private Label errorLabel;

    private final CardService cardService = new CardService();
    private Consumer<Card> onSaveCallback;

    @FXML
    public void initialize() {
        typeCombo.getItems().addAll("VISA", "MASTERCARD");
        typeCombo.setValue("VISA");
    }

    public void setOnSave(Consumer<Card> callback) {
        this.onSaveCallback = callback;
    }

    @FXML
    private void handleConfirm() {
        if (errorLabel != null) {
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
        }

        String label = (nameField.getText() != null) ? nameField.getText().trim() : "";
        String type = typeCombo.getValue();
        String limitStr = (limitField.getText() != null) ? limitField.getText().trim() : "";

        if (label.isEmpty() || type == null || limitStr.isEmpty()) {
            showError("Veuillez remplir tous les champs.");
            return;
        }

        try {
            BigDecimal limit = new BigDecimal(limitStr);
            if (limit.compareTo(BigDecimal.ZERO) <= 0) {
                showError("La limite doit être un montant positif.");
                return;
            }
            
            User user = SessionManager.getCurrentUser();
            if (user == null) {
                showError("Session utilisateur expirée.");
                return;
            }

            Card newCard = cardService.requestCard(Long.valueOf(user.getId()), type, label, limit);
            if (newCard != null) {
                if (onSaveCallback != null) onSaveCallback.accept(newCard);
                close();
            } else {
                showError("Erreur lors de la création de la carte.");
            }
        } catch (NumberFormatException e) {
            showError("Format de limite invalide.");
        }
    }

    private void showError(String msg) {
        if (errorLabel != null) {
            errorLabel.setText(msg);
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
        }
    }

    @FXML
    private void handleCancel() {
        close();
    }

    private void close() {
        Stage stage = (Stage) nameField.getScene().getWindow();
        stage.close();
    }
}
