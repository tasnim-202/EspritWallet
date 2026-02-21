package com.espritwallet.controller;

import com.espritwallet.model.Card;
import com.espritwallet.service.CardService;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class TransferController {

    @FXML private ComboBox<Card> sourceCardCombo;
    @FXML private TextField targetNumField;
    @FXML private TextField amountField;
    @FXML private Label errorLabel;

    private final CardService cardService = new CardService();
    private Runnable onSuccess;

    @FXML
    public void initialize() {
        setupCardSelector();
    }

    private void setupCardSelector() {
        sourceCardCombo.setCellFactory(lv -> new ListCell<>() {
            @Override
            protected void updateItem(Card card, boolean empty) {
                super.updateItem(card, empty);
                if (empty || card == null) setText(null);
                else {
                    String last4 = (card.getCardNumber().length() >= 4) ? 
                            card.getCardNumber().substring(card.getCardNumber().length() - 4) : "????";
                    setText((card.getLabel() != null ? card.getLabel() : "Carte") + " (..." + last4 + ") - " + card.getBalance() + " TND");
                }
            }
        });
        sourceCardCombo.setButtonCell(sourceCardCombo.getCellFactory().call(null));
    }

    public void setCards(List<Card> cards, Card currentSelection) {
        sourceCardCombo.getItems().setAll(cards);
        if (currentSelection != null) sourceCardCombo.setValue(currentSelection);
    }

    public void setOnSuccess(Runnable callback) {
        this.onSuccess = callback;
    }

    @FXML
    private void handleSend() {
        if (errorLabel != null) {
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
        }

        Card source = sourceCardCombo.getValue();
        String toCard = (targetNumField.getText() != null) ? targetNumField.getText().trim() : "";
        String amountStr = (amountField.getText() != null) ? amountField.getText().trim() : "";

        if (source == null || toCard.isEmpty() || amountStr.isEmpty()) {
            showError("Tous les champs sont obligatoires.");
            return;
        }

        if ("BLOCKED".equalsIgnoreCase(source.getStatus())) {
            showError("La carte source est bloquée.");
            return;
        }

        try {
            BigDecimal amount = new BigDecimal(amountStr);
            if (amount.compareTo(BigDecimal.ZERO) <= 0) {
                showError("Montant invalide.");
                return;
            }

            if (source.getBalance().compareTo(amount) < 0) {
                showError("Solde insuffisant (" + source.getBalance() + " TND).");
                return;
            }

            // Security Check
            TextInputDialog dialog = new TextInputDialog();
            dialog.setTitle("Sécurité");
            dialog.setHeaderText("Autorisation de transfert");
            dialog.setContentText("Veuillez saisir le code secret de la carte source :");
            
            Optional<String> result = dialog.showAndWait();
            if (result.isPresent()) {
                if (!result.get().equals(source.getSecretCode())) {
                    showError("Code secret incorrect.");
                    return;
                }

                cardService.saveTransaction(source, toCard, amount);
                if (onSuccess != null) onSuccess.run();
                
                Alert success = new Alert(Alert.AlertType.INFORMATION, "Virement effectué avec succès !");
                success.showAndWait();
                close();
            }

        } catch (NumberFormatException e) {
            showError("Veuillez saisir un montant valide.");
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
        Stage stage = (Stage) sourceCardCombo.getScene().getWindow();
        stage.close();
    }
}
