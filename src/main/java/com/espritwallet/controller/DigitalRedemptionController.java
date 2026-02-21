package com.espritwallet.controller;

import com.espritwallet.service.DigitalChequeService;
import com.espritwallet.service.DigitalChequeService.RedemptionResult;
import com.espritwallet.utils.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

public class DigitalRedemptionController {

    @FXML private TextField chequeNumberField;
    @FXML private PasswordField tokenField;
    @FXML private RadioButton walletRadio;
    @FXML private RadioButton bankRadio;
    @FXML private VBox ibanContainer;
    @FXML private TextField targetIbanField;
    @FXML private Label statusMessage;

    private final DigitalChequeService service = new DigitalChequeService();

    @FXML
    public void initialize() {
        // Toggle IBAN field visibility based on selection
        bankRadio.selectedProperty().addListener((obs, oldVal, newVal) -> {
            ibanContainer.setVisible(newVal);
            ibanContainer.setManaged(newVal);
        });
    }

    @FXML
    private void handleRedemption() {
        statusMessage.setText("");
        String number = chequeNumberField.getText().trim();
        String token = tokenField.getText().trim();
        String targetIban = bankRadio.isSelected() ? targetIbanField.getText().trim() : null;
        Integer userId = SessionManager.getCurrentUser() != null ? SessionManager.getCurrentUser().getId() : null;

        // Basic validation
        if (number.isEmpty() || token.isEmpty()) {
            showStatus("Veuillez remplir tous les champs.", Color.RED);
            return;
        }

        if (bankRadio.isSelected() && (targetIban == null || targetIban.isEmpty())) {
            showStatus("Veuillez saisir un IBAN de destination.", Color.RED);
            return;
        }

        // Call service
        RedemptionResult result = service.redeem(number, token, userId, targetIban);

        // Map result to message
        switch (result) {
            case SUCCESS:
                showStatus("✅ Succès ! L'argent a été transféré sur votre wallet.", Color.web("#10B981"));
                clearFields();
                break;
            case PENDING_BANK_OK:
                showStatus("⏳ Demande envoyée ! Un administrateur validera le transfert vers la banque.", Color.web("#F59E0B"));
                clearFields();
                break;
            case WRONG_TOKEN:
                showStatus("❌ Token incorrect. Attention aux tentatives restantes.", Color.RED);
                break;
            case BLOCKED:
                showStatus("🛑 Chèque bloqué suite à trop de tentatives infructueuses.", Color.web("#B91C1C"));
                break;
            case EXPIRED:
                showStatus("⏰ Ce chèque a expiré.", Color.web("#4B5563"));
                break;
            case ALREADY_REDEEMED:
                showStatus("⚠️ Ce chèque a déjà été encaissé.", Color.web("#F59E0B"));
                break;
            case INSUFFICIENT_FUNDS:
                showStatus("❌ Fonds insuffisants dans le compte de l'émetteur.", Color.RED);
                break;
            case NOT_FOUND:
                showStatus("🔍 Numéro de chèque introuvable.", Color.RED);
                break;
            case UNAUTHORIZED:
                showStatus("🔒 Vous n'êtes pas autorisé à encaisser ce chèque.", Color.RED);
                break;
            default:
                showStatus("❌ Une erreur est survenue lors de l'encaissement.", Color.RED);
        }
    }

    private void showStatus(String message, Color color) {
        statusMessage.setText(message);
        statusMessage.setTextFill(color);
        
        // Brief animation effect for message visibility
        statusMessage.setOpacity(0);
        javafx.animation.FadeTransition ft = new javafx.animation.FadeTransition(javafx.util.Duration.millis(300), statusMessage);
        ft.setFromValue(0);
        ft.setToValue(1);
        ft.play();
    }

    private void clearFields() {
        chequeNumberField.clear();
        tokenField.clear();
        targetIbanField.clear();
    }
}
