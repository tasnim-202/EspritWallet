package com.espritwallet.controller;

import com.espritwallet.dao.ChequeDAO;
import com.espritwallet.model.Cheque;
import com.espritwallet.model.Cheque.Status;
import com.espritwallet.model.Cheque.ClearingStatus;
import com.espritwallet.service.ChequeService;
import com.espritwallet.utils.SessionManager;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Optional;

/**
 * ADMIN Cheque Controller.
 *
 * Admin CANNOT add cheques — only monitors and takes actions:
 *   · Validate / Reject  PENDING cheques
 *   · Approve / Mark-Failed  PENDING_CLEARING cheques
 *   · Edit any field (full update)
 *   · Hard-delete REJECTED / CANCELLED / FAILED records
 */
public class AdminChequeController {

    @FXML private TableView<Cheque>            adminChequeTable;
    @FXML private TableColumn<Cheque, String>  colNum;
    @FXML private TableColumn<Cheque, String>  colSender;
    @FXML private TableColumn<Cheque, String>  colIban;
    @FXML private TableColumn<Cheque, String>  colAmount;
    @FXML private TableColumn<Cheque, String>  colDate;
    @FXML private TableColumn<Cheque, String>  colStatus;
    @FXML private TableColumn<Cheque, String>  colClearing;
    @FXML private TableColumn<Cheque, Void>    colActions;

    @FXML private Label totalChequesLabel;
    @FXML private Label internalLabel;
    @FXML private Label interbankLabel;
    @FXML private Label pendingClearingLabel;
    @FXML private Label failedLabel;
    @FXML private Label statusLabel;

    @FXML private TextField        searchField;
    @FXML private ComboBox<String> filterStatut;
    @FXML private ComboBox<String> filterClearing;
    @FXML private DatePicker       filterDateFrom;
    @FXML private DatePicker       filterDateTo;

    private final ChequeDAO     chequeDAO     = new ChequeDAO();
    private final ChequeService chequeService = new ChequeService();
    private final ObservableList<Cheque> masterData = FXCollections.observableArrayList();
    private FilteredList<Cheque> filteredData;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter DT_FMT   = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    // ─────────────────────────────────────────────────────────────
    @FXML
    public void initialize() {
        setupTable();
        setupFilters();
        loadData();
    }

    // ══════════════════════════════════ TABLE SETUP ══════════════════════════════════

    private void setupTable() {
        colNum.setCellValueFactory(cd ->
                new SimpleStringProperty(safe(cd.getValue().getChequeNumber())));
        colSender.setCellValueFactory(cd ->
                new SimpleStringProperty(String.valueOf(cd.getValue().getSenderId())));
        colIban.setCellValueFactory(cd ->
                new SimpleStringProperty(safe(cd.getValue().getReceiverIban())));
        colAmount.setCellValueFactory(cd ->
                new SimpleStringProperty(String.format("%.2f", cd.getValue().getAmount())));
        colDate.setCellValueFactory(cd -> {
            LocalDate d = cd.getValue().getIssueDate();
            return new SimpleStringProperty(d != null ? d.format(DATE_FMT) : "-");
        });
        colStatus.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getStatus() != null ? cd.getValue().getStatus().name() : ""));
        colClearing.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getClearingStatus() != null ? cd.getValue().getClearingStatus().name() : ""));

        // Amount cell
        colAmount.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) { setText(null); setGraphic(null); return; }
                Label l = new Label(item + " TND");
                l.setStyle("-fx-font-weight:700;-fx-text-fill:#1A202C;");
                setGraphic(l); setText(null);
            }
        });

        // Status badge
        colStatus.setCellFactory(col -> new TableCell<>() {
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

        // ── ACTIONS COLUMN (admin-specific) ──────────────────────────────────
        colActions.setCellFactory(col -> new TableCell<>() {
            @Override protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || getIndex() >= getTableView().getItems().size()) {
                    setGraphic(null); return;
                }
                Cheque c = getTableView().getItems().get(getIndex());
                HBox box = new HBox(5);
                box.setAlignment(Pos.CENTER_LEFT);

                // 👁 View (always)
                Button viewBtn = iconBtn("👁", "Détails", () -> handleView(c));
                // ✎ Edit (always — admin full-update)
                Button editBtn = iconBtn("✎", "Modifier", () -> handleEdit(c));
                box.getChildren().addAll(viewBtn, editBtn);

                // ── PENDING → Validate / Reject ──────────────────────
                if (c.getStatus() == Status.PENDING) {
                    Button vBtn = iconBtn("✅", "Valider",  () -> handleValidate(c));
                    Button rBtn = iconBtn("❌", "Rejeter",  () -> handleReject(c));
                    vBtn.getStyleClass().add("action-icon-success");
                    rBtn.getStyleClass().add("action-icon-danger");
                    box.getChildren().addAll(vBtn, rBtn);
                }

                // ── PENDING_CLEARING → Approve / Mark-Failed ──────────
                if (c.getClearingStatus() == ClearingStatus.PENDING_CLEARING) {
                    Button aBtn = iconBtn("🔓", "Approuver Clearing", () -> handleApproveClearing(c));
                    Button fBtn = iconBtn("⚠", "Marquer Échoué",     () -> handleMarkFailed(c));
                    aBtn.getStyleClass().add("action-icon-success");
                    fBtn.getStyleClass().add("action-icon-danger");
                    box.getChildren().addAll(aBtn, fBtn);
                }

                // ── REJECTED / CANCELLED → Delete record ──────────────
                if (c.getStatus() == Status.REJECTED || c.getStatus() == Status.CANCELLED) {
                    Button dBtn = iconBtn("🗑", "Supprimer définitivement", () -> handleDeleteRejected(c));
                    dBtn.getStyleClass().add("action-icon-danger");
                    box.getChildren().add(dBtn);
                }

                // ── Force-delete (super admin override) ───────────────
                Button forceBtn = iconBtn("🧨", "Suppression Totale (Admin)", () -> handleForceDelete(c));
                forceBtn.getStyleClass().add("action-icon-danger");
                box.getChildren().add(forceBtn);

                setGraphic(box);
            }
        });

        // Bind table
        filteredData = new FilteredList<>(masterData, p -> true);
        SortedList<Cheque> sorted = new SortedList<>(filteredData);
        sorted.comparatorProperty().bind(adminChequeTable.comparatorProperty());
        adminChequeTable.setItems(sorted);
    }

    // ══════════════════════════════════ FILTERS ══════════════════════════════════

    private void setupFilters() {
        if (filterStatut != null) {
            filterStatut.getItems().addAll("Tous", "PENDING", "VALIDATED", "REJECTED",
                                           "CANCELLED", "EXPIRED", "REDEEMED");
            filterStatut.setValue("Tous");
            filterStatut.setOnAction(e -> updateFilter());
        }
        if (filterClearing != null) {
            filterClearing.getItems().addAll("Tous", "INTERNAL", "PENDING_CLEARING", "CLEARED", "FAILED");
            filterClearing.setValue("Tous");
            filterClearing.setOnAction(e -> updateFilter());
        }
        if (searchField   != null) searchField.textProperty().addListener((o, ov, nv) -> updateFilter());
        if (filterDateFrom != null) filterDateFrom.setOnAction(e -> updateFilter());
        if (filterDateTo   != null) filterDateTo.setOnAction(e -> updateFilter());
    }

    // ══════════════════════════════════ DATA ══════════════════════════════════

    private void loadData() {
        masterData.setAll(chequeDAO.findAll());
        updateFilter();
        updateStats();
    }

    private void updateFilter() {
        if (filteredData == null) return;
        String statusF   = filterStatut   != null ? filterStatut.getValue()   : "Tous";
        String clearingF = filterClearing  != null ? filterClearing.getValue() : "Tous";
        String search    = searchField     != null ? searchField.getText().toLowerCase() : "";
        LocalDate from   = filterDateFrom  != null ? filterDateFrom.getValue()  : null;
        LocalDate to     = filterDateTo    != null ? filterDateTo.getValue()    : null;

        filteredData.setPredicate(c -> {
            boolean sM = "Tous".equals(statusF)   || (c.getStatus()        != null && c.getStatus().name().equals(statusF));
            boolean cM = "Tous".equals(clearingF) || (c.getClearingStatus() != null && c.getClearingStatus().name().equals(clearingF));
            String num  = safe(c.getChequeNumber()).toLowerCase();
            String iban = safe(c.getReceiverIban()).toLowerCase();
            boolean qM = search.isEmpty() || num.contains(search) || iban.contains(search)
                      || String.valueOf(c.getSenderId()).contains(search);
            boolean dM = true;
            if (c.getIssueDate() != null) {
                if (from != null && c.getIssueDate().isBefore(from)) dM = false;
                if (to   != null && c.getIssueDate().isAfter(to))    dM = false;
            }
            return sM && cM && qM && dM;
        });

        if (statusLabel != null)
            statusLabel.setText("Total: " + filteredData.size() + " chèques affichés");
    }

    private void updateStats() {
        if (totalChequesLabel    != null) totalChequesLabel.setText(String.valueOf(masterData.size()));
        if (internalLabel        != null) internalLabel.setText(String.valueOf(
                masterData.stream().filter(c -> c.getClearingStatus() == ClearingStatus.INTERNAL).count()));
        if (interbankLabel       != null) interbankLabel.setText(String.valueOf(
                masterData.stream().filter(c -> c.getClearingStatus() != null
                        && c.getClearingStatus() != ClearingStatus.INTERNAL).count()));
        if (pendingClearingLabel != null) pendingClearingLabel.setText(String.valueOf(
                masterData.stream().filter(c -> c.getClearingStatus() == ClearingStatus.PENDING_CLEARING).count()));
        if (failedLabel          != null) failedLabel.setText(String.valueOf(
                masterData.stream().filter(c -> c.getClearingStatus() == ClearingStatus.FAILED).count()));
    }

    // ══════════════════════════════════ ACTIONS (admin) ══════════════════════════════════

    private void handleValidate(Cheque c) {
        if (!confirm("Valider le Chèque",
                "Valider le chèque " + c.getChequeNumber()
                + " (" + String.format("%.2f TND", c.getAmount()) + ") ?")) return;
        int aid = SessionManager.getCurrentUser().getId();
        if (!chequeService.validateCheque(c.getId(), aid))
            error("Erreur lors de la validation.");
        loadData();
    }

    private void handleReject(Cheque c) {
        if (!confirm("Rejeter le Chèque",
                "Rejeter le chèque " + c.getChequeNumber()
                + " ?\nLe montant sera remboursé à l'émetteur.")) return;
        int aid = SessionManager.getCurrentUser().getId();
        if (!chequeService.rejectCheque(c.getId(), aid))
            error("Erreur lors du rejet.");
        loadData();
    }

    private void handleApproveClearing(Cheque c) {
        if (!confirm("Approuver le Clearing",
                "Approuver le clearing pour " + c.getChequeNumber() + " ?")) return;
        int aid = SessionManager.getCurrentUser().getId();
        if (!chequeService.approveClearing(c.getId(), aid))
            error("Erreur lors de l'approbation du clearing.");
        loadData();
    }

    private void handleMarkFailed(Cheque c) {
        if (!confirm("Marquer comme Échoué",
                "Marquer le clearing comme échoué pour " + c.getChequeNumber()
                + " ?\nLe montant sera remboursé.")) return;
        int aid = SessionManager.getCurrentUser().getId();
        if (!chequeService.markClearingFailed(c.getId(), aid))
            error("Erreur lors du marquage comme échoué.");
        loadData();
    }

    private void handleEdit(Cheque c) {
        Dialog<Cheque> dialog = new Dialog<>();
        dialog.setTitle("Modifier le Chèque — Admin");
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(10); grid.setVgap(10);
        grid.setPadding(new Insets(20));

        TextField  numField    = new TextField(safe(c.getChequeNumber()));
        TextField  ibanField   = new TextField(safe(c.getReceiverIban()));
        TextField  amountField = new TextField(String.valueOf(c.getAmount()));
        DatePicker issuePicker  = new DatePicker(c.getIssueDate());
        DatePicker expiryPicker = new DatePicker(c.getExpiryDate());
        ComboBox<Status>         statusCombo  = new ComboBox<>(FXCollections.observableArrayList(Status.values()));
        ComboBox<ClearingStatus> clearingCombo = new ComboBox<>(FXCollections.observableArrayList(ClearingStatus.values()));
        statusCombo.setValue(c.getStatus());
        clearingCombo.setValue(c.getClearingStatus());
        TextArea descArea = new TextArea(c.getDescription());
        descArea.setPrefRowCount(3);

        grid.add(new Label("N° Chèque:"),   0, 0); grid.add(numField,     1, 0);
        grid.add(new Label("IBAN:"),         0, 1); grid.add(ibanField,    1, 1);
        grid.add(new Label("Montant:"),      0, 2); grid.add(amountField,  1, 2);
        grid.add(new Label("Émission:"),     0, 3); grid.add(issuePicker,  1, 3);
        grid.add(new Label("Échéance:"),     0, 4); grid.add(expiryPicker, 1, 4);
        grid.add(new Label("Statut:"),       0, 5); grid.add(statusCombo,  1, 5);
        grid.add(new Label("Clearing:"),     0, 6); grid.add(clearingCombo,1, 6);
        grid.add(new Label("Description:"),  0, 7); grid.add(descArea,     1, 7);

        dialog.getDialogPane().setContent(grid);
        dialog.setResultConverter(btn -> {
            if (btn == ButtonType.OK) {
                try {
                    c.setChequeNumber(numField.getText().trim());
                    c.setReceiverIban(ibanField.getText().trim());
                    c.setAmount(Double.parseDouble(amountField.getText().trim()));
                    c.setIssueDate(issuePicker.getValue());
                    c.setExpiryDate(expiryPicker.getValue());
                    c.setStatus(statusCombo.getValue());
                    c.setClearingStatus(clearingCombo.getValue());
                    c.setDescription(descArea.getText());
                    return c;
                } catch (Exception ex) {
                    error("Données invalides: " + ex.getMessage());
                    return null;
                }
            }
            return null;
        });

        dialog.showAndWait().ifPresent(updated -> {
            if (updated != null) {
                if (!chequeService.updateCheque(updated))
                    error("Erreur lors de la mise à jour.");
                loadData();
            }
        });
    }

    private void handleDeleteRejected(Cheque c) {
        if (!confirm("Supprimer le Chèque",
                "Supprimer définitivement le chèque " + c.getChequeNumber()
                + " ?\nCette action est irréversible.")) return;
        if (!chequeService.deleteRejectedCheque(c.getId()))
            error("Impossible de supprimer ce chèque.");
        loadData();
    }

    private void handleForceDelete(Cheque c) {
        if (!confirm("⚠ SUPPRESSION FORCÉE",
                "Supprimer définitivement le chèque " + c.getChequeNumber()
                + "?\nAttention: peut fausser les soldes si déjà traité.")) return;
        if (!chequeDAO.delete(c.getId()))
            error("Erreur de suppression.");
        loadData();
    }

    private void handleView(Cheque c) {
        Dialog<Void> dialog = new Dialog<>();
        dialog.setTitle("Détails du Chèque — Admin");

        VBox content = new VBox(12);
        content.setPadding(new Insets(24));
        content.setStyle("-fx-background-color:#FFFFFF;");
        content.setMinWidth(480);

        Label title = new Label("🛡  Chèque " + safe(c.getChequeNumber()));
        title.setStyle("-fx-font-size:18px;-fx-font-weight:800;-fx-text-fill:#1A202C;");

        content.getChildren().addAll(
                title, new Separator(),
                detailRow("Numéro",           safe(c.getChequeNumber())),
                detailRow("Émetteur (ID)",     String.valueOf(c.getSenderId())),
                detailRow("Montant",           String.format("%.2f TND", c.getAmount())),
                detailRow("IBAN Dest.",        safe(c.getReceiverIban())),
                detailRow("Banque (ID)",       String.valueOf(c.getReceiverBankId())),
                detailRow("Date Émission",     c.getIssueDate()  != null ? c.getIssueDate().format(DATE_FMT)  : "-"),
                detailRow("Date Échéance",     c.getExpiryDate() != null ? c.getExpiryDate().format(DATE_FMT) : "-"),
                detailRow("Statut",            c.getStatus()         != null ? c.getStatus().name()         : "-"),
                detailRow("Clearing",          c.getClearingStatus() != null ? c.getClearingStatus().name() : "-")
        );
        if (c.getValidationDate() != null)
            content.getChildren().add(detailRow("Date Traitement", c.getValidationDate().format(DT_FMT)));
        if (c.getAdminId() != null)
            content.getChildren().add(detailRow("Admin (ID)", String.valueOf(c.getAdminId())));
        if (c.getClearingReference() != null)
            content.getChildren().add(detailRow("Réf. Clearing", c.getClearingReference()));
        if (c.getDescription() != null && !c.getDescription().isEmpty())
            content.getChildren().add(detailRow("Description", c.getDescription()));

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
        dialog.showAndWait();
    }

    @FXML
    private void handleRefresh() {
        if (filterStatut   != null) filterStatut.setValue("Tous");
        if (filterClearing != null) filterClearing.setValue("Tous");
        if (searchField    != null) searchField.clear();
        if (filterDateFrom != null) filterDateFrom.setValue(null);
        if (filterDateTo   != null) filterDateTo.setValue(null);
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
        l.setStyle("-fx-font-weight:700;-fx-text-fill:#718096;-fx-font-size:12px;-fx-min-width:155;");
        Label v = new Label(value != null ? value : "-");
        v.setStyle("-fx-text-fill:#1A202C;-fx-font-size:13px;-fx-font-weight:600;");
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

    private void error(String msg) {
        new Alert(Alert.AlertType.ERROR, msg).show();
    }

    private static String safe(String s) { return s != null ? s : ""; }

    private static String labelOf(String status) {
        return switch (status) {
            case "PENDING"   -> "⏳ En attente";
            case "VALIDATED" -> "✅ Validé";
            case "REJECTED"  -> "❌ Rejeté";
            case "CANCELLED" -> "🚫 Annulé";
            case "EXPIRED"   -> "⏰ Expiré";
            case "REDEEMED"  -> "💰 Encaissé";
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
