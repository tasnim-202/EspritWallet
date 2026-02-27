package com.espritwallet.controller;

import com.espritwallet.dao.AccountDAO;
import com.espritwallet.dao.UserDAO;
import com.espritwallet.model.Account;
import com.espritwallet.model.User;
import com.espritwallet.utils.AnimationUtil;
import com.espritwallet.utils.ImageUtil;
import com.espritwallet.utils.SceneSwitcher;
import com.espritwallet.utils.SessionManager;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.image.ImageView;
import javafx.scene.layout.*;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.net.URL;
import java.util.List;
import java.util.ResourceBundle;

/**
 * AdminDashboardController – Admin panel with user management and account management.
 */
public class AdminDashboardController implements Initializable {

    // ── Sidebar ─────────────────────────────────────────────
    @FXML private ImageView adminProfileImage;
    @FXML private Label adminNameLabel;
    @FXML private Button navUsersBtn;
    @FXML private Button navAccountsBtn;
    @FXML private Button navCreditsBtn;
    @FXML private Button navChequesBtn;
    @FXML private Button navDigitalChequesBtn;
    @FXML private Button navComplaintsBtn;
    @FXML private Button navStatisticsBtn;

    // ── Content panes ───────────────────────────────────────
    @FXML private StackPane contentStack;
    @FXML private VBox usersPane;
    @FXML private VBox accountsPane;
    @FXML private VBox creditsPane;
    @FXML private VBox chequesPane;
    @FXML private VBox digitalChequesPane;
    @FXML private VBox complaintsPane;
    @FXML private VBox statisticsPane;

    // ── Users table ─────────────────────────────────────────
    @FXML private TableView<User> usersTable;
    @FXML private TableColumn<User, String> colUserId;
    @FXML private TableColumn<User, String> colUserName;
    @FXML private TableColumn<User, String> colUserEmail;
    @FXML private TableColumn<User, String> colUserPhone;
    @FXML private TableColumn<User, String> colUserRole;
    @FXML private TableColumn<User, String> colUserStatus;
    @FXML private TableColumn<User, String> colUserVerified;

    // ── Accounts table ──────────────────────────────────────
    @FXML private TableView<Account> allAccountsTable;
    @FXML private TableColumn<Account, String> colAccId;
    @FXML private TableColumn<Account, String> colAccNumber;
    @FXML private TableColumn<Account, String> colAccOwner;
    @FXML private TableColumn<Account, String> colAccType;
    @FXML private TableColumn<Account, String> colAccBalance;
    @FXML private TableColumn<Account, String> colAccStatus;

    private final UserDAO userDAO = new UserDAO();
    private final AccountDAO accountDAO = new AccountDAO();
    private final ObservableList<User> userList = FXCollections.observableArrayList();
    private FilteredList<User> filteredUsers;
    private final ObservableList<Account> accountList = FXCollections.observableArrayList();

    // ── Search & Filter ─────────────────────────────────────
    @FXML private TextField searchField;
    @FXML private ComboBox<String> roleFilterCombo;
    @FXML private ComboBox<String> statusFilterCombo;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        User admin = SessionManager.getCurrentUser();
        if (admin != null) {
            adminNameLabel.setText(admin.getFullName());
            ImageUtil.loadAvatar(admin.getProfileImage(), adminProfileImage);
        }

        // ── Users table columns ──────────────────────────────
        colUserId.setCellValueFactory(cd ->
                new SimpleStringProperty(String.valueOf(cd.getValue().getId())));
        colUserName.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getFullName()));
        colUserEmail.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getEmail()));
        colUserPhone.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getPhone() != null ? cd.getValue().getPhone() : "-"));
        colUserRole.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getRole()));
        colUserStatus.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getAccountStatus()));
        colUserVerified.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().isEmailVerified() ? "✅" : "❌"));

        // ── Accounts table columns ───────────────────────────
        colAccId.setCellValueFactory(cd ->
                new SimpleStringProperty(String.valueOf(cd.getValue().getId())));
        colAccNumber.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getAccountNumber()));
        colAccOwner.setCellValueFactory(cd -> {
            User owner = userDAO.findById(cd.getValue().getUserId());
            return new SimpleStringProperty(owner != null ? owner.getFullName() : "ID:" + cd.getValue().getUserId());
        });
        colAccType.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getAccountType()));
        colAccBalance.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getBalance().toPlainString() + " TND"));
        colAccStatus.setCellValueFactory(cd ->
                new SimpleStringProperty(cd.getValue().getStatus()));

        // ── Filter Initialization ────────────────────────────
        filteredUsers = new FilteredList<>(userList, p -> true);

        roleFilterCombo.setItems(FXCollections.observableArrayList("Tous", "ADMIN", "USER"));
        roleFilterCombo.setValue("Tous");
        
        statusFilterCombo.setItems(FXCollections.observableArrayList("Tous", "ACTIVE", "SUSPENDED"));
        statusFilterCombo.setValue("Tous");

        // Listeners for filtering
        searchField.textProperty().addListener((observable, oldValue, newValue) -> updateFilter());
        roleFilterCombo.valueProperty().addListener((observable, oldValue, newValue) -> updateFilter());
        statusFilterCombo.valueProperty().addListener((observable, oldValue, newValue) -> updateFilter());

        // Wrap the FilteredList in a SortedList.
        SortedList<User> sortedData = new SortedList<>(filteredUsers);
        sortedData.comparatorProperty().bind(usersTable.comparatorProperty());

        usersTable.setItems(sortedData);
        allAccountsTable.setItems(accountList);

        refreshUsers();

        javafx.application.Platform.runLater(() ->
                AnimationUtil.fadeIn(contentStack.getScene().getRoot(), 400));
    }

    private void updateFilter() {
        String searchText = searchField.getText().toLowerCase();
        String roleFilter = roleFilterCombo.getValue();
        String statusFilter = statusFilterCombo.getValue();

        filteredUsers.setPredicate(user -> {
            // 1. Role Filter
            if (roleFilter != null && !"Tous".equals(roleFilter)) {
                if (!user.getRole().equalsIgnoreCase(roleFilter)) return false;
            }

            // 2. Status Filter
            if (statusFilter != null && !"Tous".equals(statusFilter)) {
                if (!user.getAccountStatus().equalsIgnoreCase(statusFilter)) return false;
            }

            // 3. Search Text (Name, Email, Phone)
            if (searchText == null || searchText.isEmpty()) return true;

            return user.getFullName().toLowerCase().contains(searchText)
                    || user.getEmail().toLowerCase().contains(searchText)
                    || (user.getPhone() != null && user.getPhone().contains(searchText));
        });
    }

    @FXML
    private void handleResetFilters() {
        searchField.clear();
        roleFilterCombo.setValue("Tous");
        statusFilterCombo.setValue("Tous");
    }

    // ── TAB SWITCHING ───────────────────────────────────────
    @FXML
    private void showUsersTab() {
        usersPane.setVisible(true); accountsPane.setVisible(false); creditsPane.setVisible(false); chequesPane.setVisible(false); complaintsPane.setVisible(false); digitalChequesPane.setVisible(false); statisticsPane.setVisible(false);
        navUsersBtn.getStyleClass().add("active");
        navAccountsBtn.getStyleClass().remove("active");
        navCreditsBtn.getStyleClass().remove("active");
        navChequesBtn.getStyleClass().remove("active");
        navDigitalChequesBtn.getStyleClass().remove("active");
        navComplaintsBtn.getStyleClass().remove("active");
        navStatisticsBtn.getStyleClass().remove("active");
        refreshUsers();
    }

    @FXML
    private void showAccountsTab() {
        usersPane.setVisible(false); accountsPane.setVisible(true); creditsPane.setVisible(false); chequesPane.setVisible(false); complaintsPane.setVisible(false); digitalChequesPane.setVisible(false); statisticsPane.setVisible(false);
        navAccountsBtn.getStyleClass().add("active");
        navUsersBtn.getStyleClass().remove("active");
        navCreditsBtn.getStyleClass().remove("active");
        navChequesBtn.getStyleClass().remove("active");
        navDigitalChequesBtn.getStyleClass().remove("active");
        navComplaintsBtn.getStyleClass().remove("active");
        navStatisticsBtn.getStyleClass().remove("active");
        refreshAccounts();
    }

    @FXML
    private void showCreditsTab() {
        usersPane.setVisible(false); accountsPane.setVisible(false); creditsPane.setVisible(true); chequesPane.setVisible(false); complaintsPane.setVisible(false); digitalChequesPane.setVisible(false); statisticsPane.setVisible(false);
        navCreditsBtn.getStyleClass().add("active");
        navUsersBtn.getStyleClass().remove("active");
        navAccountsBtn.getStyleClass().remove("active");
        navChequesBtn.getStyleClass().remove("active");
        navDigitalChequesBtn.getStyleClass().remove("active");
        navComplaintsBtn.getStyleClass().remove("active");
        navStatisticsBtn.getStyleClass().remove("active");
        
        try {
            javafx.scene.Node view = javafx.fxml.FXMLLoader.load(getClass().getResource("/com/espritwallet/view/AdminCreditDashboard.fxml"));
            creditsPane.getChildren().setAll(view);
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void showChequesTab() {
        usersPane.setVisible(false); accountsPane.setVisible(false); creditsPane.setVisible(false); complaintsPane.setVisible(false); digitalChequesPane.setVisible(false); statisticsPane.setVisible(false);
        chequesPane.setVisible(true);
        navChequesBtn.getStyleClass().add("active");
        navUsersBtn.getStyleClass().remove("active");
        navAccountsBtn.getStyleClass().remove("active");
        navCreditsBtn.getStyleClass().remove("active");
        navDigitalChequesBtn.getStyleClass().remove("active");
        navComplaintsBtn.getStyleClass().remove("active");
        navStatisticsBtn.getStyleClass().remove("active");

        try {
            javafx.scene.Node view = javafx.fxml.FXMLLoader.load(getClass().getResource("/com/espritwallet/view/AdminChequesView.fxml"));
            chequesPane.getChildren().setAll(view);
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void showComplaintsTab() {
        usersPane.setVisible(false); accountsPane.setVisible(false); creditsPane.setVisible(false); chequesPane.setVisible(false); digitalChequesPane.setVisible(false); statisticsPane.setVisible(false);
        complaintsPane.setVisible(true);
        navComplaintsBtn.getStyleClass().add("active");
        navUsersBtn.getStyleClass().remove("active");
        navAccountsBtn.getStyleClass().remove("active");
        navCreditsBtn.getStyleClass().remove("active");
        navChequesBtn.getStyleClass().remove("active");
        navDigitalChequesBtn.getStyleClass().remove("active");
        navStatisticsBtn.getStyleClass().remove("active");

        try {
            javafx.scene.Node view = javafx.fxml.FXMLLoader.load(getClass().getResource("/com/espritwallet/view/AdminComplaintsView.fxml"));
            complaintsPane.getChildren().setAll(view);
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void showDigitalChequesTab() {
        usersPane.setVisible(false); accountsPane.setVisible(false); creditsPane.setVisible(false); chequesPane.setVisible(false); complaintsPane.setVisible(false); statisticsPane.setVisible(false);
        digitalChequesPane.setVisible(true);
        navDigitalChequesBtn.getStyleClass().add("active");
        navUsersBtn.getStyleClass().remove("active");
        navAccountsBtn.getStyleClass().remove("active");
        navCreditsBtn.getStyleClass().remove("active");
        navChequesBtn.getStyleClass().remove("active");
        navComplaintsBtn.getStyleClass().remove("active");
        navStatisticsBtn.getStyleClass().remove("active");

        try {
            javafx.scene.Node view = javafx.fxml.FXMLLoader.load(getClass().getResource("/com/espritwallet/view/AdminDigitalChequesView.fxml"));
            digitalChequesPane.getChildren().setAll(view);
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void showStatisticsTab() {
        usersPane.setVisible(false); accountsPane.setVisible(false); creditsPane.setVisible(false); chequesPane.setVisible(false); complaintsPane.setVisible(false); digitalChequesPane.setVisible(false);
        statisticsPane.setVisible(true);
        navStatisticsBtn.getStyleClass().add("active");
        navUsersBtn.getStyleClass().remove("active");
        navAccountsBtn.getStyleClass().remove("active");
        navCreditsBtn.getStyleClass().remove("active");
        navChequesBtn.getStyleClass().remove("active");
        navComplaintsBtn.getStyleClass().remove("active");
        navDigitalChequesBtn.getStyleClass().remove("active");

        try {
            javafx.scene.Node view = javafx.fxml.FXMLLoader.load(getClass().getResource("/com/espritwallet/view/AdminStatisticsView.fxml"));
            statisticsPane.getChildren().setAll(view);
        } catch (java.io.IOException e) {
            e.printStackTrace();
        }
    }

    // ── REFRESH DATA ────────────────────────────────────────
    private void refreshUsers() {
        userList.setAll(userDAO.getAllUsers());
    }

    private void refreshAccounts() {
        accountList.setAll(accountDAO.getAllAccounts());
    }

    // ══════════════════════════════════════════════════════════
    //  USER MANAGEMENT
    // ══════════════════════════════════════════════════════════

    @FXML
    private void handleAddUser() {
        Dialog<User> dialog = buildUserDialog(null);
        dialog.showAndWait().ifPresent(user -> {
            user.setEmailVerified(true); // admin-created users are pre-verified
            if (userDAO.register(user)) refreshUsers();
            else showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de créer l'utilisateur.");
        });
    }

    @FXML
    private void handleEditUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert(Alert.AlertType.WARNING, "Attention", "Sélectionnez un utilisateur."); return; }

        Dialog<User> dialog = buildUserDialog(selected);
        dialog.showAndWait().ifPresent(user -> {
            user.setId(selected.getId());
            if (userDAO.adminUpdateUser(user)) refreshUsers();
            else showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de modifier l'utilisateur.");
        });
    }

    @FXML
    private void handleResetPassword() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert(Alert.AlertType.WARNING, "Attention", "Sélectionnez un utilisateur."); return; }

        TextInputDialog dialog = new TextInputDialog();
        dialog.setTitle("Réinitialiser le mot de passe");
        dialog.setHeaderText("Nouveau mot de passe pour " + selected.getFullName());
        dialog.setContentText("Mot de passe :");

        dialog.showAndWait().ifPresent(newPw -> {
            String error = com.espritwallet.security.PasswordValidator.validate(newPw);
            if (error != null) {
                showAlert(Alert.AlertType.WARNING, "Mot de passe invalide", error);
                return;
            }
            if (userDAO.updatePassword(selected.getId(), newPw)) {
                showAlert(Alert.AlertType.INFORMATION, "Succès", "Mot de passe réinitialisé avec succès.");
            } else {
                showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible de réinitialiser le mot de passe.");
            }
        });
    }

    @FXML
    private void handleDeleteUser() {
        User selected = usersTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert(Alert.AlertType.WARNING, "Attention", "Sélectionnez un utilisateur."); return; }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmer");
        confirm.setHeaderText("Supprimer l'utilisateur " + selected.getFullName() + " ?");
        confirm.setContentText("Tous ses comptes seront également supprimés !");
        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK && userDAO.deleteUser(selected.getId())) refreshUsers();
        });
    }

    // ══════════════════════════════════════════════════════════
    //  ACCOUNT MANAGEMENT
    // ══════════════════════════════════════════════════════════

    @FXML
    private void handleActivateAccount() {
        Account selected = allAccountsTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert(Alert.AlertType.WARNING, "Attention", "Sélectionnez un compte."); return; }
        selected.setStatus("Active");
        if (accountDAO.update(selected)) refreshAccounts();
    }

    @FXML
    private void handleSuspendAccount() {
        Account selected = allAccountsTable.getSelectionModel().getSelectedItem();
        if (selected == null) { showAlert(Alert.AlertType.WARNING, "Attention", "Sélectionnez un compte."); return; }
        selected.setStatus("Bloqué");
        if (accountDAO.update(selected)) refreshAccounts();
    }

    // ── GO TO SETTINGS ──────────────────────────────────────
    @FXML
    private void goToProfileSettings() {
        Stage stage = (Stage) adminNameLabel.getScene().getWindow();
        SceneSwitcher.switchScene(stage, "/com/espritwallet/view/ProfileSettings.fxml");
    }

    // ── LOGOUT ──────────────────────────────────────────────
    @FXML
    private void handleLogout() {
        SessionManager.clearSession();
        Stage stage = (Stage) adminNameLabel.getScene().getWindow();
        SceneSwitcher.switchScene(stage, "/com/espritwallet/view/Login.fxml");
    }

    // ── USER DIALOG ─────────────────────────────────────────
    private Dialog<User> buildUserDialog(User existing) {
        boolean isEdit = (existing != null);
        Dialog<User> dialog = new Dialog<>();
        dialog.setTitle(isEdit ? "Modifier l'Utilisateur" : "Nouvel Utilisateur");

        ButtonType saveBtnType = new ButtonType(isEdit ? "Enregistrer" : "Créer", ButtonBar.ButtonData.OK_DONE);
        dialog.getDialogPane().getButtonTypes().addAll(saveBtnType, ButtonType.CANCEL);

        GridPane grid = new GridPane();
        grid.setHgap(12);  grid.setVgap(14);
        grid.setPadding(new Insets(20, 20, 10, 20));

        TextField firstNameField = new TextField(isEdit ? existing.getFirstName() : "");
        firstNameField.setPromptText("Prénom (Lettres uniquement)");
        
        TextField lastNameField = new TextField(isEdit ? existing.getLastName() : "");
        lastNameField.setPromptText("Nom (Lettres uniquement)");

        TextField emailField = new TextField(isEdit ? existing.getEmail() : "");
        emailField.setPromptText("email@example.com");
        
        TextField phoneField = new TextField(isEdit && existing.getPhone() != null ? existing.getPhone() : "");
        phoneField.setPromptText("8 chiffres (ex: 55443322)");

        PasswordField pwField = new PasswordField();
        pwField.setPromptText(isEdit ? "(laisser vide = garder l'ancien)" : "Min 8 car.");

        ComboBox<String> roleCombo = new ComboBox<>();
        roleCombo.getItems().addAll("USER", "ADMIN");
        roleCombo.setValue(isEdit ? existing.getRole() : "USER");

        ComboBox<String> statusCombo = new ComboBox<>();
        statusCombo.getItems().addAll("ACTIVE", "SUSPENDED");
        statusCombo.setValue(isEdit ? existing.getAccountStatus() : "ACTIVE");

        grid.add(new Label("Prénom :"), 0, 0);         grid.add(firstNameField, 1, 0);
        grid.add(new Label("Nom :"), 0, 1);            grid.add(lastNameField, 1, 1);
        grid.add(new Label("Email :"), 0, 2);          grid.add(emailField, 1, 2);
        grid.add(new Label("Téléphone :"), 0, 3);      grid.add(phoneField, 1, 3);
        grid.add(new Label("Mot de passe :"), 0, 4);   grid.add(pwField, 1, 4);
        grid.add(new Label("Rôle :"), 0, 5);           grid.add(roleCombo, 1, 5);
        grid.add(new Label("Statut :"), 0, 6);         grid.add(statusCombo, 1, 6);

        ColumnConstraints cc = new ColumnConstraints();
        cc.setHgrow(Priority.ALWAYS); cc.setMinWidth(220);
        grid.getColumnConstraints().addAll(new ColumnConstraints(), cc);
        dialog.getDialogPane().setContent(grid);

        // Validation Filter to prevent closing
        final Button btSave = (Button) dialog.getDialogPane().lookupButton(saveBtnType);
        btSave.addEventFilter(javafx.event.ActionEvent.ACTION, event -> {
            String first = firstNameField.getText().trim();
            String last  = lastNameField.getText().trim();
            String email = emailField.getText().trim();
            String phone = phoneField.getText().trim();
            String pw    = pwField.getText();

            StringBuilder errors = new StringBuilder();

            // Strict Validation Rules
            if (!first.matches("^[a-zA-ZÀ-ÿ\\s-]+$")) errors.append("- Prénom invalide (lettres uniquement)\n");
            if (!last.matches("^[a-zA-ZÀ-ÿ\\s-]+$")) errors.append("- Nom invalide (lettres uniquement)\n");
            
            // Email Validation
            if (!com.espritwallet.security.InputSanitizer.isValidEmail(email)) {
                errors.append("- Email invalide\n");
            }

            // Phone Validation (Strict 8 digits)
            if (!phone.matches("^\\d{8}$")) {
                errors.append("- Téléphone doit contenir exactement 8 chiffres\n");
            }

            // Password (if provided or new user)
             if (!pw.isEmpty() || !isEdit) {
                 String pwErr = com.espritwallet.security.PasswordValidator.validate(pw);
                 if (pwErr != null) errors.append("- ").append(pwErr).append("\n");
            }

            if (errors.length() > 0) {
                event.consume(); // Prevent dialog close
                showAlert(Alert.AlertType.WARNING, "Validation", errors.toString());
            }
        });

        dialog.setResultConverter(btn -> {
            if (btn == saveBtnType) {
                // If we are here, validation passed
                User u = new User(
                        firstNameField.getText().trim(),
                        lastNameField.getText().trim(),
                        emailField.getText().trim(),
                        (pwField.getText().isEmpty() && isEdit) ? existing.getPasswordHash() : pwField.getText(),
                        phoneField.getText().trim(),
                        roleCombo.getValue()
                );
                u.setAccountStatus(statusCombo.getValue());
                u.setEmailVerified(isEdit ? existing.isEmailVerified() : true);
                return u;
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
