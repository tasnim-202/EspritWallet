package com.espritwallet.controller;

import com.espritwallet.dao.AccountDAO;
import com.espritwallet.model.Account;
import com.espritwallet.model.User;
import com.espritwallet.utils.AnimationUtil;
import com.espritwallet.utils.ImageUtil;
import com.espritwallet.utils.SceneSwitcher;
import com.espritwallet.utils.SessionManager;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.net.URL;
import java.text.DecimalFormat;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

/**
 * DashboardController – User dashboard with account CRUD.
 */
public class DashboardController implements Initializable {

    @FXML private ImageView profileImage;
    @FXML private Label userNameLabel;
    @FXML private Label userEmailLabel;
    @FXML private Label roleLabel;
    @FXML private HBox cardsContainer;
    @FXML private Label totalBalanceLabel;
    @FXML private Label accountCountLabel;
    @FXML private Label activeCountLabel;
    @FXML private TableView<Account> accountsTable;
    @FXML private TableColumn<Account, String> colNumber;
    @FXML private TableColumn<Account, String> colType;
    @FXML private TableColumn<Account, String> colBalance;
    @FXML private TableColumn<Account, String> colStatus;

    private final AccountDAO accountDAO = new AccountDAO();
    private final ObservableList<Account> accountList = FXCollections.observableArrayList();
    private final DecimalFormat df = new DecimalFormat("#,##0.00");

    @FXML private VBox dashboardContent;
    @FXML private BorderPane rootPane;

    @FXML
    private void handleDashboard() {
        if (rootPane != null) {
             rootPane.setCenter(dashboardContent);
        }
    }

    @FXML
    private void handleCartes() {
        loadView("/com/espritwallet/view/CardsView.fxml");
    }

    @FXML
    private void handleCheques() {
        loadView("/com/espritwallet/view/ChequesView.fxml");
    }

    @FXML
    private void handleCredits() {
        loadView("/com/espritwallet/view/UserCreditDashboard.fxml");
    }

    @FXML
    private void handleComplaints() {
        loadView("/com/espritwallet/view/UserComplaintsView.fxml");
    }

    @FXML
    private void handleDigitalRedemption() {
        loadView("/com/espritwallet/view/DigitalRedemptionView.fxml");
    }

    private void loadView(String fxmlPath) {
        try {
            javafx.scene.Node view = javafx.fxml.FXMLLoader.load(getClass().getResource(fxmlPath));
            if (rootPane != null) {
                rootPane.setCenter(view);
            }
        } catch (java.io.IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Erreur de Navigation", "Impossible de charger la vue: " + e.getMessage());
        }
    }

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;

        userNameLabel.setText(user.getFullName());
        userEmailLabel.setText(user.getEmail());
        roleLabel.setText(user.getRole());
        ImageUtil.loadAvatar(user.getProfileImage(), profileImage);

        // Table columns
        colNumber.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getAccountNumber()));
        colType.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getAccountType()));
        colBalance.setCellValueFactory(cd ->
                new SimpleStringProperty(df.format(cd.getValue().getBalance()) + " TND"));
        colStatus.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getStatus()));

        // Status color coding
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) { setText(null); setStyle(""); return; }
                setText(status);
                switch (status) {
                    case "Active" -> setStyle("-fx-text-fill: #00B074; -fx-font-weight: bold;");
                    case "Bloqué" -> setStyle("-fx-text-fill: #FF3B5C; -fx-font-weight: bold;");
                    default       -> setStyle("-fx-text-fill: #7A8BA0; -fx-font-weight: bold;");
                }
            }
        });

        accountsTable.setItems(accountList);
        refreshData();

        // Animations
        javafx.application.Platform.runLater(() -> {
            AnimationUtil.fadeIn(accountsTable.getScene().getRoot(), 400);
            for (int i = 0; i < cardsContainer.getChildren().size(); i++) {
                AnimationUtil.fadeSlideIn(cardsContainer.getChildren().get(i), 400, i * 120);
            }
        });
    }

    private void refreshData() {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;

        List<Account> accounts = accountDAO.getByUser(user.getId());
        accountList.setAll(accounts);

        BigDecimal total = accountDAO.getTotalBalance(user.getId());
        totalBalanceLabel.setText(df.format(total) + " TND");
        accountCountLabel.setText(String.valueOf(accounts.size()));

        long activeCount = accounts.stream()
                .filter(a -> "Active".equalsIgnoreCase(a.getStatus())).count();
        activeCountLabel.setText(String.valueOf(activeCount));
    }

    // ── ADD ACCOUNT ─────────────────────────────────────────
    @FXML
    private void handleAddAccount() {
        Dialog<Account> dialog = buildAccountDialog(null);
        dialog.showAndWait().ifPresent(account -> {
            if (accountDAO.create(account)) refreshData();
            else showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de créer le compte.");
        });
    }

    // ── EDIT ACCOUNT ────────────────────────────────────────
    @FXML
    private void handleEditAccount() {
        Account selected = accountsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Attention", "Sélectionnez un compte.");
            return;
        }
        Dialog<Account> dialog = buildAccountDialog(selected);
        dialog.showAndWait().ifPresent(account -> {
            account.setId(selected.getId());
            if (accountDAO.update(account)) refreshData();
            else showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de modifier le compte.");
        });
    }

    // ── DELETE ACCOUNT ──────────────────────────────────────
    @FXML
    private void handleDeleteAccount() {
        Account selected = accountsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Attention", "Sélectionnez un compte.");
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmer");
        confirm.setHeaderText("Supprimer le compte " + selected.getAccountNumber() + " ?");
        confirm.setContentText("Cette action est irréversible.");
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK && accountDAO.delete(selected.getId())) refreshData();
        });
    }

    // ── GO TO SETTINGS ──────────────────────────────────────
    @FXML
    private void goToSettings() {
        Stage stage = (Stage) userNameLabel.getScene().getWindow();
        SceneSwitcher.switchScene(stage, "/com/espritwallet/view/ProfileSettings.fxml");
    }

    // ── LOGOUT ──────────────────────────────────────────────
    @FXML
    private void handleLogout() {
        SessionManager.clearSession();
        Stage stage = (Stage) userNameLabel.getScene().getWindow();
        SceneSwitcher.switchScene(stage, "/com/espritwallet/view/Login.fxml");
    }

    // ── Account dialog builder ──────────────────────────────
    private Dialog<Account> buildAccountDialog(Account existing) {
        boolean isEdit = (existing != null);
        Dialog<Account> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Modifier le Compte" : "Nouveau Compte");
        dialog.setHeaderText(isEdit ? "Modifier les informations" : "Créer un nouveau compte");

        ButtonType saveBtn = new ButtonType(isEdit ? "Enregistrer" : "Créer",
                ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtn, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12); grid.setVgap(14);
        grid.setPadding(new Insets(20, 20, 10, 20));

        TextField numberField = new TextField();
        numberField.setEditable(false);
        numberField.setStyle("-fx-background-color: #EDF2F7; -fx-background-radius: 8; -fx-padding: 8 12;");
        numberField.setText(isEdit ? existing.getAccountNumber() : accountDAO.generateAccountNumber());

        ComboBox<String> typeCombo = new ComboBox<>();
        typeCombo.getItems().addAll("Courant", "Épargne", "Professionnel");
        typeCombo.setMaxWidth(Double.MAX_VALUE);
        if (isEdit) typeCombo.setValue(existing.getAccountType());

        TextField balanceField = new TextField();
        balanceField.setPromptText("0.00");
        if (isEdit) balanceField.setText(existing.getBalance().toPlainString());

        ComboBox<String> statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll("Active", "Bloqué", "Fermé");
        statusCombo.setMaxWidth(Double.MAX_VALUE);
        statusCombo.setValue(isEdit ? existing.getStatus() : "Active");

        grid.add(new Label("N° Compte :"), 0, 0);  grid.add(numberField, 1, 0);
        grid.add(new Label("Type :"), 0, 1);        grid.add(typeCombo, 1, 1);
        grid.add(new Label("Solde (TND) :"), 0, 2); grid.add(balanceField, 1, 2);
        grid.add(new Label("Statut :"), 0, 3);      grid.add(statusCombo, 1, 3);

        ColumnConstraints cc = new ColumnConstraints();
        cc.setHgrow(Priority.ALWAYS); cc.setMinWidth(220);
        grid.getColumnConstraints().addAll(new ColumnConstraints(), cc);
        dialog.getDialogPane().setContent(grid);

        dialog.setResultConverter(btn -> {
            if (btn == saveBtn) {
                try {
                    BigDecimal balance = new BigDecimal(balanceField.getText().trim());
                    String type = typeCombo.getValue();
                    String status = statusCombo.getValue();
                    if (type == null || status == null) return null;
                    return new Account(numberField.getText(), balance, type, status,
                            SessionManager.getCurrentUser().getId());
                } catch (NumberFormatException e) {
                    showAlert(Alert.AlertType.WARNING, "Erreur", "Montant invalide.");
                }
            }
            return null;
        });
        return dialog;
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title); alert.setHeaderText(null); alert.setContentText(content);
        alert.showAndWait();
    }
}
