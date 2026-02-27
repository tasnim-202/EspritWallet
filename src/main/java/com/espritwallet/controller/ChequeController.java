package com.espritwallet.controller;

import com.espritwallet.dao.ChequeDAO;
import com.espritwallet.model.Cheque;
import com.espritwallet.model.Cheque.Status;
import com.espritwallet.model.Cheque.ClearingStatus;
import com.espritwallet.model.User;
import com.espritwallet.service.ChequeService;
import com.espritwallet.service.ChequeService.RedemptionResult;
import com.espritwallet.utils.SessionManager;

import javafx.scene.control.ButtonBar;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * USER Cheque Controller — enforces:
 *  • Add / Edit expiry / Delete  →  only for PENDING cheques owned by this user
 *  • Redeem (encaisser)          →  only for RECEIVED cheques in VALIDATED status
 *  • View details                →  always available for all statuses
 */
public class ChequeController {

    @FXML private TextField       searchField;
    @FXML private ComboBox<String> filterCombo;
    @FXML private ComboBox<String> filterBank;
    @FXML private DatePicker      filterDateFrom;
    @FXML private DatePicker      filterDateTo;
    @FXML private TableView<Cheque> chequeTable;
    @FXML private TableColumn<Cheque, String> colNumero;
    @FXML private TableColumn<Cheque, String> colBeneficiaire;
    @FXML private TableColumn<Cheque, String> colMontant;
    @FXML private TableColumn<Cheque, String> colDate;
    @FXML private TableColumn<Cheque, String> colDateEcheance;
    @FXML private TableColumn<Cheque, String> colStatut;
    @FXML private TableColumn<Cheque, String> colClearing;
    @FXML private TableColumn<Cheque, String> colValidation;
    @FXML private TableColumn<Cheque, String> colSecureCode;
    @FXML private TableColumn<Cheque, String> colAttempts;
    @FXML private TableColumn<Cheque, Void>   colActions;
    @FXML private Label statusLabel;
    @FXML private Label totalSentLabel;
    @FXML private Label totalReceivedLabel;
    @FXML private Label pendingChequesLabel;
    @FXML private Label interbankChequesLabel;
    @FXML private Button sentTab;
    @FXML private Button receivedTab;
    @FXML private Button globalRedeemBtn;

    private final ChequeDAO    chequeDAO    = new ChequeDAO();
    private final ChequeService chequeService = new ChequeService();
    private final ObservableList<Cheque> masterData = FXCollections.observableArrayList();
    private FilteredList<Cheque> filteredData;
    private boolean showSent = true;   // true = Émis tab, false = Reçus tab

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DT_FMT   = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // ─────────────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        setupTable();
        setupFilters();
        loadData();
        updateTabStyle();
    }

    // ══════════════════════════════════ TABLE SETUP ══════════════════════════════════

    private void setupTable() {
        if (chequeTable == null) return;

        colNumero.setCellValueFactory(cd ->
                new SimpleStringProperty(safe(cd.getValue().getChequeNumber())));
        colBeneficiaire.setCellValueFactory(cd ->
                new SimpleStringProperty(safe(cd.getValue().getReceiverIban())));
        colMontant.setCellValueFactory(cd ->
                new SimpleStringProperty(String.format("%.2f", cd.getValue().getAmount())));
        colDate.setCellValueFactory(cd -> {
            LocalDate d = cd.getValue().getIssueDate();
            return new SimpleStringProperty(d != null ? d.format(DATE_FMT) : "-");
        });
        colDateEcheance.setCellValueFactory(cd -> {
            LocalDate d = cd.getValue().getExpiryDate();
            return new SimpleStringProperty(d != null ? d.format(DATE_FMT) : "-");
        });
        colStatut.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getStatus() != null ? cd.getValue().getStatus().name() : ""));
        colClearing.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getClearingStatus() != null ? cd.getValue().getClearingStatus().name() : ""));
        colValidation.setCellValueFactory(cd ->
                cd.getValue().getValidationDate() != null
                        ? new SimpleStringProperty(cd.getValue().getValidationDate().format(DT_FMT))
                        : new SimpleStringProperty("-"));

        colSecureCode.setCellValueFactory(cd -> {
            String token = cd.getValue().getSecureToken();
            if (token == null || token.isEmpty()) return new SimpleStringProperty("-");
            // Mask the code in the table for privacy
            return new SimpleStringProperty("●●●●●●●●");
        });

        colAttempts.setCellValueFactory(cd ->
                new SimpleStringProperty(String.valueOf(cd.getValue().getFailedAttempts()) + "/3"));


        // Amount cell
        colMontant.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setGraphic(null); return; }
                Label l = new Label(item + " TND");
                l.setStyle("-fx-font-weight: 700; -fx-text-fill: #1A202C;");
                setGraphic(l); setText(null);
            }
        });

        // Status badge
        colStatut.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isEmpty()) { setText(null); setGraphic(null); return; }
                Label b = new Label(labelOf(item));
                b.setStyle(statusStyle(item));
                setGraphic(b); setText(null);
            }
        });

        // Clearing badge
        colClearing.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null || item.isEmpty()) { setText(null); setGraphic(null); return; }
                Label b = new Label(item.replace("_", " "));
                b.setStyle(clearingStyle(item));
                setGraphic(b); setText(null);
            }
        });

        // Attempts cell styling
        colAttempts.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setGraphic(null); return; }
                Label l = new Label(item);
                if (item.startsWith("1/3")) l.setStyle("-fx-text-fill: #F59E0B; -fx-font-weight: 700;");
                else if (item.startsWith("2/3")) l.setStyle("-fx-text-fill: #EF4444; -fx-font-weight: 700;");
                else if (item.startsWith("3/3")) l.setStyle("-fx-text-fill: #991B1B; -fx-font-weight: 900;");
                setGraphic(l); setText(null);
            }
        });

        // ── ACTIONS COLUMN (user-specific logic) ──────────────────────────────────
        colActions.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null); return;
                }
                Cheque c  = getTableView().getItems().get(getIndex());
                HBox   box = new HBox(6);
                box.setAlignment(Pos.CENTER_LEFT);

                // 👁 View — always visible
                Button viewBtn = iconBtn("👁", "Détails", () -> handleView(c));
                box.getChildren().add(viewBtn);

                if (showSent) {
                    // ── SENT tab: only PENDING cheques can be modified / deleted ──
                    if (c.getStatus() == Status.PENDING) {
                        Button editBtn   = iconBtn("📅", "Modifier Échéance", () -> handleEditExpiry(c));
                        Button cancelBtn = iconBtn("✕",  "Annuler le chèque",  () -> handleCancel(c));
                        Button deleteBtn = iconBtn("🗑",  "Supprimer",          () -> handleSoftDelete(c));
                        cancelBtn.getStyleClass().add("action-icon-danger");
                        deleteBtn.getStyleClass().add("action-icon-danger");
                        box.getChildren().addAll(editBtn, cancelBtn, deleteBtn);
                    }
                    // Non-PENDING: status badge only (no edit/delete)
                } else {
                    // ── RECEIVED tab ──
                    // Row buttons are now view-only details. Redemption is global.
                    if (c.getStatus() == Status.REDEEMED) {
                        Label done = new Label("✅ Encaissé");
                        done.setStyle("-fx-text-fill: #10B981; -fx-font-weight: 700; -fx-font-size: 11px;");
                        box.getChildren().add(done);
                    }
                }

                setGraphic(box);
            }
        });

        // Bind table to filtered+sorted data immediately
        filteredData = new FilteredList<>(masterData, p -> true);
        SortedList<Cheque> sorted = new SortedList<>(filteredData);
        sorted.comparatorProperty().bind(chequeTable.comparatorProperty());
        chequeTable.setItems(sorted);
    }

    // ══════════════════════════════════ FILTERS ══════════════════════════════════

    private void setupFilters() {
        if (filterCombo != null) {
            filterCombo.getItems().addAll("Tous", "PENDING", "VALIDATED", "REJECTED",
                                          "CANCELLED", "EXPIRED", "REDEEMED");
            filterCombo.setValue("Tous");
            filterCombo.setOnAction(e -> updateFilter());
        }
        if (filterBank != null) {
            filterBank.getItems().addAll("Tous", "Interne", "Interbancaire");
            filterBank.setValue("Tous");
            filterBank.setOnAction(e -> updateFilter());
        }
        if (searchField  != null) searchField.textProperty().addListener((o,ov,nv) -> updateFilter());
        if (filterDateFrom != null) filterDateFrom.setOnAction(e -> updateFilter());
        if (filterDateTo   != null) filterDateTo.setOnAction(e -> updateFilter());
    }

    // ══════════════════════════════════ DATA LOADING ══════════════════════════════════

    private void loadData() {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;

        if (showSent) {
            masterData.setAll(chequeService.getSentCheques(user.getId()));
        } else {
            String iban = user.getIban();
            if (iban != null && !iban.isEmpty()) {
                masterData.setAll(chequeService.getReceivedCheques(iban));
            } else {
                masterData.clear();
            }
        }
        updateFilter();
        updateStats();
    }

    private void updateFilter() {
        if (filteredData == null) return;
        String status  = filterCombo    != null ? filterCombo.getValue()    : "Tous";
        String bank    = filterBank     != null ? filterBank.getValue()     : "Tous";
        String search  = searchField    != null ? searchField.getText().toLowerCase() : "";
        LocalDate from = filterDateFrom != null ? filterDateFrom.getValue() : null;
        LocalDate to   = filterDateTo   != null ? filterDateTo.getValue()   : null;

        filteredData.setPredicate(c -> {
            boolean sMatch = "Tous".equals(status) ||
                    (c.getStatus() != null && c.getStatus().name().equalsIgnoreCase(status));
            boolean bMatch = true;
            if ("Interne".equals(bank))       bMatch = c.getClearingStatus() == ClearingStatus.INTERNAL;
            else if ("Interbancaire".equals(bank)) bMatch = c.getClearingStatus() != ClearingStatus.INTERNAL;
            String num  = safe(c.getChequeNumber()).toLowerCase();
            String iban = safe(c.getReceiverIban()).toLowerCase();
            boolean qMatch = search.isEmpty() || num.contains(search) || iban.contains(search);
            boolean dMatch = true;
            if (c.getIssueDate() != null) {
                if (from != null && c.getIssueDate().isBefore(from)) dMatch = false;
                if (to   != null && c.getIssueDate().isAfter(to))    dMatch = false;
            }
            return sMatch && bMatch && qMatch && dMatch;
        });

        if (statusLabel != null)
            statusLabel.setText("Total: " + filteredData.size() + " chèques affichés");
    }

    private void updateStats() {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;
        int sentCount     = chequeService.getSentCheques(user.getId()).size();
        int receivedCount = 0;
        if (user.getIban() != null && !user.getIban().isEmpty())
            receivedCount = chequeService.getReceivedCheques(user.getIban()).size();

        long pending   = masterData.stream().filter(c -> c.getStatus()        == Status.PENDING).count();
        long interbank = masterData.stream().filter(c -> c.getClearingStatus() != null &&
                                                         c.getClearingStatus() != ClearingStatus.INTERNAL).count();

        if (totalSentLabel       != null) totalSentLabel.setText(String.valueOf(sentCount));
        if (totalReceivedLabel   != null) totalReceivedLabel.setText(String.valueOf(receivedCount));
        if (pendingChequesLabel  != null) pendingChequesLabel.setText(String.valueOf(pending));
        if (interbankChequesLabel != null) interbankChequesLabel.setText(String.valueOf(interbank));
    }

    // ══════════════════════════════════ TAB TOGGLE ══════════════════════════════════

    @FXML private void handleSentTab()     { showSent = true;  updateTabStyle(); loadData(); }
    @FXML private void handleReceivedTab() { showSent = false; updateTabStyle(); loadData(); }

    private void updateTabStyle() {
        if (sentTab == null || receivedTab == null) return;
        sentTab.getStyleClass().removeAll("tab-toggle-active");
        receivedTab.getStyleClass().removeAll("tab-toggle-active");
        (showSent ? sentTab : receivedTab).getStyleClass().add("tab-toggle-active");
        
        // Toggle global button and security columns based on tab context
        if (globalRedeemBtn != null) {
            globalRedeemBtn.setVisible(!showSent);
            globalRedeemBtn.setManaged(!showSent);
        }
        if (colSecureCode != null) colSecureCode.setVisible(!showSent);
        if (colAttempts != null)   colAttempts.setVisible(!showSent);
    }

    // ══════════════════════════════════ ACTIONS ══════════════════════════════════

    /** Open the "Nouveau Chèque" form (user-initiated) */
    @FXML
    private void handleNewCheque() {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(
                    getClass().getResource("/com/espritwallet/view/ChequeFormView.fxml"));
            VBox root = loader.load();
            javafx.stage.Stage stage = new javafx.stage.Stage();
            stage.setTitle("Nouveau Chèque");
            stage.setScene(new javafx.scene.Scene(root));
            stage.initModality(javafx.stage.Modality.APPLICATION_MODAL);
            stage.showAndWait();
            loadData();
        } catch (IOException e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR,
                "Impossible d'ouvrir le formulaire: " + e.getMessage()).show();
        }
    }

    /** Cancel a PENDING cheque (refund applies) */
    private void handleCancel(Cheque c) {
        if (c.getStatus() != Status.PENDING) {
            info("Action impossible", "Seuls les chèques en attente peuvent être annulés."); return;
        }
        if (!confirm("Annuler le Chèque",
                "Voulez-vous annuler le chèque " + c.getChequeNumber()
                + " ?\nLe montant de " + String.format("%.2f TND", c.getAmount())
                + " sera remboursé.")) return;

        if (chequeService.cancelCheque(c.getId(), SessionManager.getCurrentUser().getId())) {
            loadData();
        } else {
            error("Impossible d'annuler ce chèque.");
        }
    }

    /** Edit expiry date of a PENDING cheque */
    private void handleEditExpiry(Cheque c) {
        if (c.getStatus() != Status.PENDING) {
            info("Action impossible", "Seuls les chèques en attente peuvent être modifiés."); return;
        }
        Dialog<LocalDate> dialog = new Dialog<>();
        dialog.setTitle("Modifier la Date d'Échéance");
        dialog.setHeaderText("Chèque: " + c.getChequeNumber());

        DatePicker picker = new DatePicker(c.getExpiryDate());
        picker.setDayCellFactory(dp -> new DateCell() {
            @Override public void updateItem(LocalDate item, boolean empty) {
                super.updateItem(item, empty);
                setDisable(item.isBefore(LocalDate.now()) || item.isBefore(c.getIssueDate()));
            }
        });

        VBox content = new VBox(12, new Label("Nouvelle date d'échéance:"), picker);
        content.setPadding(new Insets(20));
        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);
        dialog.setResultConverter(btn -> btn == ButtonType.OK ? picker.getValue() : null);

        dialog.showAndWait().ifPresent(newDate -> {
            if (chequeService.editExpiryDate(c.getId(),
                    SessionManager.getCurrentUser().getId(), newDate)) {
                loadData();
            } else {
                error("Impossible de modifier la date d'échéance.");
            }
        });
    }

    /** Soft-delete a PENDING cheque (marks CANCELLED + refund) */
    private void handleSoftDelete(Cheque c) {
        if (c.getStatus() != Status.PENDING) {
            info("Action impossible", "Seuls les chèques en attente peuvent être supprimés."); return;
        }
        if (!confirm("Supprimer le Chèque",
                "Supprimer le chèque " + c.getChequeNumber()
                + " ?\nCette action est irréversible. Le montant sera remboursé.")) return;

        if (chequeService.softDeleteCheque(c.getId(), SessionManager.getCurrentUser().getId())) {
            loadData();
        } else {
            error("Impossible de supprimer ce chèque.");
        }
    }

    /**
     * GLOBAL REDEEM — triggers the manual entry form for any received cheque.
     * User must enter both the Cheque Number and the Security Code.
     */
    @FXML
    private void handleGlobalRedeem() {
        Dialog<String[]> dialog = new Dialog<>();
        dialog.setTitle("💰 Encaisser un Chèque Numérique");
        dialog.setHeaderText(null);

        VBox content = new VBox(16);
        content.setPadding(new Insets(24));
        content.setStyle("-fx-background-color: #FFFFFF;");
        content.setMinWidth(420);

        Label title = new Label("💰  Encaissement Manuel");
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 800; -fx-text-fill: #1A202C;");

        Label subtitle = new Label("Saisissez les informations du chèque pour l'encaisser instantanément.");
        subtitle.setStyle("-fx-text-fill: #718096; -fx-font-size: 13px; -fx-wrap-text: true;");

        // Cheque number field (Manual Input)
        Label numLabel = new Label("N° Chèque (ex: CHQ-XXXX)");
        numLabel.setStyle("-fx-font-weight: 700; -fx-text-fill: #4A5568; -fx-font-size: 12px;");
        TextField numField = new TextField();
        numField.setPromptText("CHQ-XXXXXXXX");
        numField.setStyle("-fx-border-color: #E2E8F0; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10; -fx-font-size: 14px; -fx-font-weight: 700;");

        // Secure code field
        Label codeLabel = new Label("🔒 Code de Sécurité");
        codeLabel.setStyle("-fx-font-weight: 700; -fx-text-fill: #4A5568; -fx-font-size: 12px;");
        TextField codeField = new TextField();
        codeField.setPromptText("Saisissez le code à 10 caractères");
        codeField.setStyle("-fx-border-color: #E2E8F0; -fx-border-radius: 8; -fx-background-radius: 8; -fx-padding: 10; -fx-font-size: 14px; -fx-font-weight: 600;");

        // Warning
        Label attemptsLabel = new Label("⚠️ Sécurité: 3 tentatives maximum par chèque.");
        attemptsLabel.setStyle("-fx-text-fill: #F59E0B; -fx-font-size: 11px; -fx-font-weight: 600;");

        content.getChildren().addAll(title, subtitle, new Separator(),
                numLabel, numField, codeLabel, codeField, attemptsLabel);

        dialog.getDialogPane().setContent(content);
        ButtonType redeemBtnType = new ButtonType("💰 Valider l'Encaissement", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(redeemBtnType, ButtonType.CANCEL);

        // Style the Encaisser button
        dialog.getDialogPane().lookupButton(redeemBtnType).setStyle(
            "-fx-background-color: #0A84FF; -fx-text-fill: white; -fx-font-weight: 700; " +
            "-fx-background-radius: 10; -fx-padding: 10 24; -fx-cursor: hand;");

        dialog.setResultConverter(btn -> {
            if (btn == redeemBtnType) {
                return new String[]{numField.getText().trim(), codeField.getText().trim()};
            }
            return null;
        });

        dialog.showAndWait().ifPresent(result -> {
            String chequeNum = result[0];
            String secureCode = result[1];

            if (chequeNum.isEmpty() || secureCode.isEmpty()) {
                error("Veuillez remplir tous les champs.");
                return;
            }

            User user = SessionManager.getCurrentUser();
            RedemptionResult redemptionResult = chequeService.redeemCheque(chequeNum, secureCode, user.getId());

            Alert alert = new Alert(redemptionResult == RedemptionResult.SUCCESS
                    ? Alert.AlertType.INFORMATION : Alert.AlertType.ERROR);
            alert.setTitle(redemptionResult == RedemptionResult.SUCCESS ? "Succès" : "Erreur");
            alert.setHeaderText(null);
            alert.setContentText(redemptionResult.toMessage());
            alert.showAndWait();

            loadData();
        });
    }

    /** View-only detail dialog — available for all statuses */
    private void handleView(Cheque c) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Détails du Chèque");

        VBox content = new VBox(14);
        content.setPadding(new Insets(24));
        content.setStyle("-fx-background-color: #FFFFFF;");
        content.setMinWidth(440);

        Label title = new Label("🧾  Chèque " + safe(c.getChequeNumber()));
        title.setStyle("-fx-font-size: 18px; -fx-font-weight: 800; -fx-text-fill: #1A202C;");

        content.getChildren().addAll(
                title, new Separator(),
                detailRow("Numéro",           safe(c.getChequeNumber())),
                detailRow("Montant",           String.format("%.2f TND", c.getAmount())),
                detailRow("IBAN Bénéficiaire", safe(c.getReceiverIban())),
                detailRow("Date d'Émission",   c.getIssueDate()  != null ? c.getIssueDate().format(DATE_FMT)  : "-"),
                detailRow("Date d'Échéance",   c.getExpiryDate() != null ? c.getExpiryDate().format(DATE_FMT) : "-"),
                detailRow("Statut",            c.getStatus()        != null ? c.getStatus().name()        : "-"),
                detailRow("Clearing",          c.getClearingStatus() != null ? c.getClearingStatus().name() : "-")
        );
        // Show secure token ONLY for sent cheques (so sender can share it)
        if (showSent && c.getSecureToken() != null && !c.getSecureToken().isEmpty()) {
            HBox tokenRow = detailRow("🔐 Code Sécurité", c.getSecureToken());
            tokenRow.setStyle("-fx-background-color: #FEF3C7; -fx-background-radius: 8; -fx-padding: 8 12;");
            content.getChildren().add(tokenRow);
        }
        if (c.getValidationDate() != null)
            content.getChildren().add(detailRow("Traitement", c.getValidationDate().format(DT_FMT)));
        if (c.getDescription() != null && !c.getDescription().isEmpty())
            content.getChildren().add(detailRow("Description", c.getDescription()));
        if (c.getClearingReference() != null)
            content.getChildren().add(detailRow("Réf. Clearing", c.getClearingReference()));

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    @FXML
    private void handleRefresh() {
        if (filterCombo    != null) filterCombo.setValue("Tous");
        if (filterBank     != null) filterBank.setValue("Tous");
        if (filterDateFrom != null) filterDateFrom.setValue(null);
        if (filterDateTo   != null) filterDateTo.setValue(null);
        if (searchField    != null) searchField.clear();
        loadData();
    }

    // ══════════════════════════════════ HELPERS ══════════════════════════════════

    private Button iconBtn(String icon, String tip, Runnable action) {
        Button b = new Button(icon);
        b.getStyleClass().add("action-icon-btn");
        b.setTooltip(new Tooltip(tip));
        b.setOnAction(e -> action.run());
        return b;
    }

    private HBox detailRow(String label, String value) {
        Label l = new Label(label + ":");
        l.setStyle("-fx-font-weight: 700; -fx-text-fill: #718096; -fx-font-size: 12px; -fx-min-width: 145;");
        Label v = new Label(value != null ? value : "-");
        v.setStyle("-fx-text-fill: #1A202C; -fx-font-size: 13px; -fx-font-weight: 600;");
        HBox row = new HBox(10, l, v);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private boolean confirm(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.CONFIRMATION);
        a.setTitle(title);
        a.setHeaderText(null);
        a.setContentText(msg);
        return a.showAndWait().map(b -> b == ButtonType.OK).orElse(false);
    }

    private void info(String title, String msg) {
        Alert a = new Alert(Alert.AlertType.INFORMATION, msg);
        a.setTitle(title);
        a.setHeaderText(null);
        a.showAndWait();
    }

    private void error(String msg) {
        new Alert(Alert.AlertType.ERROR, msg).show();
    }

    private static String safe(String s) { return s != null ? s : ""; }

    private static String labelOf(String status) {
        return switch (status) {
            case "PENDING"        -> "⏳ En attente";
            case "VALIDATED"      -> "✅ Validé";
            case "REJECTED"       -> "❌ Rejeté";
            case "CANCELLED"      -> "🚫 Annulé";
            case "EXPIRED"        -> "⏰ Expiré";
            case "REDEEMED"       -> "💰 Encaissé";
            default -> status;
        };
    }

    private static String statusStyle(String s) {
        return switch (s) {
            case "PENDING"   -> "-fx-background-color:#FEF3C7;-fx-text-fill:#92400E;-fx-background-radius:6;-fx-padding:3 8;-fx-font-weight:700;-fx-font-size:11px;";
            case "VALIDATED" -> "-fx-background-color:#D1FAE5;-fx-text-fill:#065F46;-fx-background-radius:6;-fx-padding:3 8;-fx-font-weight:700;-fx-font-size:11px;";
            case "REJECTED"  -> "-fx-background-color:#FEE2E2;-fx-text-fill:#991B1B;-fx-background-radius:6;-fx-padding:3 8;-fx-font-weight:700;-fx-font-size:11px;";
            case "CANCELLED" -> "-fx-background-color:#F3F4F6;-fx-text-fill:#6B7280;-fx-background-radius:6;-fx-padding:3 8;-fx-font-weight:700;-fx-font-size:11px;";
            case "EXPIRED"   -> "-fx-background-color:#EDE9FE;-fx-text-fill:#7C3AED;-fx-background-radius:6;-fx-padding:3 8;-fx-font-weight:700;-fx-font-size:11px;";
            case "REDEEMED"  -> "-fx-background-color:#D1FAE5;-fx-text-fill:#166534;-fx-background-radius:6;-fx-padding:3 8;-fx-font-weight:700;-fx-font-size:11px;";
            default -> "-fx-background-color:#E5E7EB;-fx-text-fill:#374151;-fx-background-radius:6;-fx-padding:3 8;-fx-font-size:11px;";
        };
    }

    private static String clearingStyle(String s) {
        String base = "-fx-background-radius:6;-fx-padding:3 8;-fx-font-size:10px;";
        return switch (s) {
            case "INTERNAL"         -> base + "-fx-background-color:#DBEAFE;-fx-text-fill:#1E40AF;";
            case "PENDING_CLEARING" -> base + "-fx-background-color:#FEF3C7;-fx-text-fill:#92400E;";
            case "CLEARED"          -> base + "-fx-background-color:#D1FAE5;-fx-text-fill:#065F46;";
            case "FAILED"           -> base + "-fx-background-color:#FEE2E2;-fx-text-fill:#991B1B;";
            default -> base + "-fx-background-color:#F3F4F6;-fx-text-fill:#6B7280;";
        };
    }
}
