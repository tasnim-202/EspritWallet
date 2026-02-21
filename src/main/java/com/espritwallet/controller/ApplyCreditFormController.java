package com.espritwallet.controller;

import com.espritwallet.dao.CreditDAO;
import com.espritwallet.model.Credit;
import com.espritwallet.model.User;
import com.espritwallet.service.CreditService;
import com.espritwallet.utils.SessionManager;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.sql.SQLException;

public class ApplyCreditFormController {

    @FXML private TextField amountField;
    @FXML private TextField durationField;
    @FXML private TextField rateField;
    @FXML private Label monthlyLabel;
    @FXML private Label totalLabel;
    @FXML private Label errorLabel;

    private final CreditService creditService = new CreditService();
    private final CreditDAO creditDao = new CreditDAO();
    private Runnable onSaveCallback;

    @FXML
    public void initialize() {
        amountField.textProperty().addListener((obs, old, val) -> updateCalculations());
        durationField.textProperty().addListener((obs, old, val) -> updateCalculations());
    }

    public void setOnSave(Runnable callback) {
        this.onSaveCallback = callback;
    }

    private void updateCalculations() {
        try {
            BigDecimal amount = new BigDecimal(amountField.getText().replace(",", "."));
            int duration = Integer.parseInt(durationField.getText());
            BigDecimal rate = new BigDecimal(rateField.getText());

            BigDecimal total = creditService.calculateTotal(amount, rate, duration);
            BigDecimal monthly = creditService.calculateMonthly(total, duration);

            totalLabel.setText(String.format("%.2f TND", total));
            monthlyLabel.setText(String.format("%.2f TND", monthly));
            errorLabel.setVisible(false);
        } catch (Exception e) {
            totalLabel.setText("0.00 TND");
            monthlyLabel.setText("0.00 TND");
        }
    }

    @FXML
    private void handleSubmit() {
        try {
            User user = SessionManager.getCurrentUser();
            if (user == null) throw new Exception("Session expirée.");

            BigDecimal amount = new BigDecimal(amountField.getText().replace(",", "."));
            int duration = Integer.parseInt(durationField.getText());
            BigDecimal rate = new BigDecimal(rateField.getText());

            if (amount.compareTo(BigDecimal.ZERO) <= 0) throw new Exception("Montant invalide.");
            if (duration <= 0) throw new Exception("Durée invalide.");

            BigDecimal total = creditService.calculateTotal(amount, rate, duration);
            BigDecimal monthly = creditService.calculateMonthly(total, duration);

            // Eligibility check
            if (!creditService.isEligible(user.getRevenu(), monthly)) {
                throw new Exception("Capacité de remboursement insuffisante (ratio d'endettement > 40%).");
            }

            Credit c = new Credit();
            c.setUserId(user.getId());
            c.setAmount(amount);
            c.setInterestRate(rate);
            c.setDurationMonths(duration);
            c.setMonthlyPayment(monthly);
            c.setTotalAmount(total);
            c.setStatus(Credit.Status.PENDING);

            creditDao.create(c);

            if (onSaveCallback != null) onSaveCallback.run();
            close();

        } catch (Exception e) {
            errorLabel.setText("Erreur: " + e.getMessage());
            errorLabel.setVisible(true);
        }
    }

    @FXML
    private void handleCancel() {
        close();
    }

    private void close() {
        ((Stage) amountField.getScene().getWindow()).close();
    }
}
