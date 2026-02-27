package com.espritwallet.controller;

import com.espritwallet.dao.AccountDAO;
import com.espritwallet.dao.BankDAO;
import com.espritwallet.model.Bank;
import com.espritwallet.model.Cheque;
import com.espritwallet.security.InputValidator;
import com.espritwallet.service.ChequeService;
import com.espritwallet.utils.SessionManager;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.util.List;

/**
 * ChequeFormController — handles the "Confirmer l'Émission" form.
 *
 * LIFECYCLE (Pending-First):
 *   User fills form → clicks "Confirmer l'Émission"
 *     → Cheque saved with status = PENDING
 *     → Balance is NOT deducted yet
 *     → User sees a confirmation dialog explaining the cheque awaits admin validation
 *     → Admin validates → balance deducted, receiver credited
 */
public class ChequeFormController {

    @FXML private TextField        amountField;
    @FXML private DatePicker       dateEm;
    @FXML private DatePicker       dateEch;
    @FXML private TextField        benField;
    @FXML private TextField        accField;       // IBAN
    @FXML private ComboBox<Bank>   bankCombo;
    @FXML private TextField        descField;
    @FXML private Label            errorLabel;
    @FXML private Label            balanceLabel;
    @FXML private Label            amountStatusLabel;

    private final ChequeService chequeService = new ChequeService();
    private final BankDAO       bankDAO       = new BankDAO();
    private final AccountDAO    accountDAO    = new AccountDAO();
    private List<Bank>          banks;
    private double              currentBalance = 0;

    // ─────────────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        loadBanks();
        setupListeners();

        dateEm.setValue(LocalDate.now());
        dateEch.setValue(LocalDate.now().plusMonths(1));

        if (SessionManager.getCurrentUser() != null) {
            java.math.BigDecimal total = accountDAO.getTotalBalance(
                    SessionManager.getCurrentUser().getId());
            currentBalance = total.doubleValue();
            balanceLabel.setText(String.format("Solde disponible: %,.2f TND", currentBalance));
        }

        if (errorLabel != null) {
            errorLabel.setVisible(false);
            errorLabel.setManaged(false);
        }
    }

    // ══════════════════════════════════ BANKS ══════════════════════════════════

    private void loadBanks() {
        banks = bankDAO.findAll();
        bankCombo.getItems().setAll(banks);
        bankCombo.setCellFactory(param -> new ListCell<>() {
            @Override
            protected void updateItem(Bank item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getBankName());
            }
        });
        bankCombo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Bank item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getBankName());
            }
        });
    }

    // ══════════════════════════════════ LISTENERS ══════════════════════════════════

    private void setupListeners() {
        // Auto-detect bank from IBAN prefix
        accField.textProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null && newVal.length() >= 10) {
                // Assuming SessionManager.getCurrentUser().getBankId() returns an Integer
                // and we want to compare it as a String with "1"
                if (SessionManager.getCurrentUser() != null &&
                    SessionManager.getCurrentUser().getBankId() != null &&
                    !String.valueOf(SessionManager.getCurrentUser().getBankId()).equals("1")) {
                    autoDetectBank(newVal);
                }
            }
        });

        // Real-time amount validation
        amountField.textProperty().addListener((obs, oldVal, newVal) ->
                Platform.runLater(this::validateAmountRealTime));
    }

    private void validateAmountRealTime() {
        try {
            String text = amountField.getText().trim();
            if (text.isEmpty()) {
                amountStatusLabel.setText("");
                amountField.getStyleClass().removeAll("input-valid", "input-invalid");
                balanceLabel.getStyleClass().remove("balance-badge-danger");
                return;
            }

            double amount = Double.parseDouble(text);
            boolean balanceOk = amount <= currentBalance;
            boolean minOk     = amount >= 500;

            amountField.getStyleClass().removeAll("input-valid", "input-invalid");

            if (!balanceOk) {
                amountStatusLabel.setText("⚠️ Solde insuffisant");
                amountStatusLabel.setStyle("-fx-text-fill: #E53E3E;");
                amountField.getStyleClass().add("input-invalid");
                balanceLabel.getStyleClass().add("balance-badge-danger");
            } else if (!minOk) {
                amountStatusLabel.setText("⚠️ Minimum 500 TND");
                amountStatusLabel.setStyle("-fx-text-fill: #ED8936;");
                amountField.getStyleClass().add("input-invalid");
                balanceLabel.getStyleClass().remove("balance-badge-danger");
            } else {
                amountStatusLabel.setText("✓ Valide");
                amountStatusLabel.setStyle("-fx-text-fill: #48BB78;");
                amountField.getStyleClass().add("input-valid");
                balanceLabel.getStyleClass().remove("balance-badge-danger");
            }
        } catch (NumberFormatException e) {
            amountStatusLabel.setText("❌ Format invalide");
            amountStatusLabel.setStyle("-fx-text-fill: #F56565;");
            amountField.getStyleClass().add("input-invalid");
        }
    }

    private void autoDetectBank(String iban) {
        if (iban.length() >= 7) {
            String bankCode = iban.substring(4, 7);
            for (Bank b : banks) {
                if (b.getBankCode().contains(bankCode)) {
                    bankCombo.setValue(b);
                    break;
                }
            }
        }
    }

    // ══════════════════════════════════ SUBMIT ══════════════════════════════════

    /**
     * "Confirmer l'Émission" button handler.
     *
     * Creates the cheque in PENDING status — no balance deduction.
     * Shows a clear confirmation dialog explaining that admin must validate.
     */
    @FXML
    private void handleSave() {
        hideError();
        try {
            // ── Collect and validate inputs ──────────────────────────────────────
            double    amount  = parseAmount();
            LocalDate emDate  = dateEm.getValue();
            LocalDate echDate = dateEch.getValue();
            String    iban    = accField.getText().trim();
            Bank      bank    = bankCombo.getValue();
            String    desc    = descField.getText().trim();

            if (emDate  == null) throw new Exception("Veuillez sélectionner une date d'émission.");
            if (echDate == null) throw new Exception("Veuillez sélectionner une date d'échéance.");
            if (bank    == null) throw new Exception("Veuillez sélectionner une banque.");
            if (!InputValidator.isValidIban(iban))
                throw new Exception("Format IBAN invalide (24 caractères, préfixe TN).");
            if (!InputValidator.isValidExpiryDate(echDate))
                throw new Exception("La date d'échéance doit être entre aujourd'hui et 6 mois.");

            Integer userBankId = SessionManager.getCurrentUser().getBankId();
            boolean isInterbank = userBankId == null
                    || !Integer.valueOf(bank.getId()).equals(userBankId);

            if (!InputValidator.isValidAmount(amount, currentBalance, isInterbank)) {
                if (amount < 500)
                    throw new Exception("Le montant minimum d'un chèque est de 500 TND.");
                String msg = amount > currentBalance
                        ? "Solde insuffisant pour couvrir ce chèque."
                        : "Montant invalide ou limite interbancaire dépassée.";
                throw new Exception(msg);
            }

            // ── Build cheque — ALWAYS PENDING ────────────────────────────────────
            Cheque cheque = new Cheque();
            cheque.setSenderId(SessionManager.getCurrentUser().getId());
            cheque.setAmount(amount);
            cheque.setIssueDate(emDate);
            cheque.setExpiryDate(echDate);
            cheque.setReceiverIban(iban);
            cheque.setReceiverBankId(bank.getId());
            cheque.setDescription(desc);
            cheque.setStatus(Cheque.Status.PENDING);   // Always PENDING at creation
            cheque.setClearingStatus(
                    isInterbank ? Cheque.ClearingStatus.PENDING_CLEARING
                                : Cheque.ClearingStatus.INTERNAL);

            // ── Submit — service stores it WITHOUT deducting balance ──────────────
            if (chequeService.createCheque(cheque)) {
                close();
                showPendingConfirmation(cheque);   // Inform user about pending status
            } else {
                // If balance check passed but this failed, it's likely a DB error (missing columns)
                throw new Exception("Échec de la création. Vérifiez votre solde ET assurez-vous d'avoir exécuté le script SQL (secure_token).");
            }

        } catch (Exception e) {
            e.printStackTrace();
            showError(e.getMessage());
        }
    }

    // ══════════════════════════════════ PENDING CONFIRMATION DIALOG ══════════════════════════════════

    /**
     * Shows a clear, informative dialog after successful cheque submission.
     * Explains to the user that the cheque is in PENDING status and must be
     * validated by an administrator before any money is moved.
     */
    private void showPendingConfirmation(Cheque cheque) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Chèque Soumis avec Succès");
        alert.setHeaderText(null);

        // Custom content
        VBox content = new VBox(16);
        content.setPadding(new Insets(10, 0, 10, 0));
        content.setMinWidth(420);

        // ── Status banner ────────────────────────────────────────────────
        HBox banner = new HBox(12);
        banner.setAlignment(Pos.CENTER_LEFT);
        banner.setStyle(
            "-fx-background-color: #FEF3C7; " +
            "-fx-background-radius: 10; " +
            "-fx-padding: 14 18;");

        Label icon = new Label("⏳");
        icon.setStyle("-fx-font-size: 28px;");
        VBox bannerText = new VBox(4);
        Label bannerTitle = new Label("En Attente de Validation");
        bannerTitle.setStyle("-fx-font-size: 15px; -fx-font-weight: 800; -fx-text-fill: #92400E;");
        Label bannerSub = new Label("Votre chèque a été enregistré. Un administrateur doit le valider.");
        bannerSub.setStyle("-fx-font-size: 12px; -fx-text-fill: #92400E;");
        bannerText.getChildren().addAll(bannerTitle, bannerSub);
        banner.getChildren().addAll(icon, bannerText);

        // ── Cheque details ────────────────────────────────────────────────
        VBox details = new VBox(10);
        details.setStyle(
            "-fx-background-color: #F8FAFC; " +
            "-fx-background-radius: 10; " +
            "-fx-padding: 14 18; " +
            "-fx-border-color: #E2E8F0; " +
            "-fx-border-radius: 10; -fx-border-width: 1;");

        details.getChildren().addAll(
            detailRow("N° Chèque",  cheque.getChequeNumber()),
            detailRow("Montant",    String.format("%.2f TND", cheque.getAmount())),
            detailRow("IBAN Dest.", cheque.getReceiverIban()),
            detailRow("Échéance",   cheque.getExpiryDate() != null
                    ? cheque.getExpiryDate().toString() : "-"),
            detailRow("Type",       cheque.getClearingStatus() == Cheque.ClearingStatus.INTERNAL
                    ? "Interne EspritWallet" : "Interbancaire")
        );

        // ── What happens next ─────────────────────────────────────────────
        VBox steps = new VBox(8);
        Label stepsTitle = new Label("📋  Ce qui se passe ensuite:");
        stepsTitle.setStyle("-fx-font-weight: 800; -fx-font-size: 13px; -fx-text-fill: #4A5568;");
        Label step1 = new Label("1️⃣  Votre chèque est visible dans l'onglet « Mes Chèques → Émis »");
        Label step2 = new Label("2️⃣  Un administrateur examine et valide (ou rejette) le chèque");
        Label step3 = new Label("3️⃣  Si validé, le montant est débité de votre compte");
        Label step4 = new Label("4️⃣  Le bénéficiaire reçoit et encaisse le chèque");
        Label noteLabel = new Label("💡 Votre solde n'est PAS encore débité.");
        noteLabel.setStyle("-fx-font-weight: 700; -fx-text-fill: #10B981; -fx-font-size: 12px;");
        for (Label l : new Label[]{step1, step2, step3, step4}) {
            l.setStyle("-fx-font-size: 12px; -fx-text-fill: #4A5568;");
            l.setWrapText(true);
        }
        steps.getChildren().addAll(stepsTitle, step1, step2, step3, step4, noteLabel);

        content.getChildren().addAll(banner, details, steps);
        alert.getDialogPane().setContent(content);
        alert.getDialogPane().setMinWidth(500);
        alert.showAndWait();
    }

    private HBox detailRow(String label, String value) {
        Label l = new Label(label + ":");
        l.setStyle("-fx-font-weight: 700; -fx-text-fill: #718096; -fx-font-size: 12px; -fx-min-width: 120;");
        Label v = new Label(value != null ? value : "-");
        v.setStyle("-fx-font-size: 12px; -fx-font-weight: 600; -fx-text-fill: #1A202C;");
        HBox row = new HBox(8, l, v);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    // ══════════════════════════════════ HELPERS ══════════════════════════════════

    private double parseAmount() throws Exception {
        try {
            return Double.parseDouble(amountField.getText().trim());
        } catch (NumberFormatException e) {
            throw new Exception("Montant invalide.");
        }
    }

    private void showError(String msg) {
        errorLabel.setText("⚠  " + msg);
        errorLabel.setVisible(true);
        errorLabel.setManaged(true);
    }

    private void hideError() {
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }

    @FXML
    private void handleCancel() { close(); }

    @FXML
    private void handleOpenScanner() {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                getClass().getResource("/com/espritwallet/view/SmartScannerView.fxml")
            );
            javafx.scene.Parent root = loader.load();
            
            SmartScannerController controller = loader.getController();
            controller.setOnDataConfirmed(data -> {
                javafx.application.Platform.runLater(() -> {
                    amountField.setText(data.get("amount"));
                    accField.setText(data.get("iban"));
                    try {
                        dateEch.setValue(java.time.LocalDate.parse(data.get("date")));
                    } catch (Exception e) {
                        // fallback if date format is odd
                    }
                    // Trigger any validation listeners
                    validateAmountRealTime(); 
                });
            });
            
            Stage stage = new Stage();
            stage.setTitle("Scanner de Chèque Intelligent");
            stage.setScene(new javafx.scene.Scene(root));
            stage.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            stage.showAndWait();
            
        } catch (java.io.IOException e) {
            e.printStackTrace();
            showError("Impossible d'ouvrir le scanner.");
        }
    }

    private void close() {
        Stage stage = (Stage) amountField.getScene().getWindow();
        stage.close();
    }
}
