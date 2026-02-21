package com.espritwallet.controller;

import com.espritwallet.dao.UserDAO;
import com.espritwallet.model.User;
import com.espritwallet.security.InputSanitizer;
import com.espritwallet.security.PasswordValidator;
import com.espritwallet.utils.*;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;

import java.io.File;
import java.net.URL;
import java.util.ResourceBundle;

/**
 * ProfileSettingsController – User profile settings:
 * change name, email, password, phone, image, toggle 2FA.
 */
public class ProfileSettingsController implements Initializable {

    // ── Sidebar ─────────────────────────────────────────────
    @FXML private ImageView sidebarProfileImage;
    @FXML private Label sidebarNameLabel;
    @FXML private Label sidebarEmailLabel;

    // ── Profile image ───────────────────────────────────────
    @FXML private ImageView profilePreview;

    // ── Personal info ───────────────────────────────────────
    // ── Personal info ───────────────────────────────────────
    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private Label emailWarning;
    @FXML private Label profileMessage;

    // ── Password ────────────────────────────────────────────
    @FXML private PasswordField currentPasswordField;
    @FXML private PasswordField newPasswordField;
    @FXML private PasswordField confirmNewPasswordField;
    @FXML private Label passwordMessage;

    // ── 2FA ─────────────────────────────────────────────────
    @FXML private Label twoFaStatusLabel;
    @FXML private Button toggleTwoFaBtn;
    @FXML private Label twoFaMessage;
    
    // ── Email Verification ──────────────────────────────────
    @FXML private Button verifyEmailBtn;
    @FXML private Label verifiedBadge;
    @FXML private Label unverifiedBadge;

    private final UserDAO userDAO = new UserDAO();
    private final com.espritwallet.dao.OtpDAO otpDAO = new com.espritwallet.dao.OtpDAO();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;

        // Pre-fill profile info
        firstNameField.setText(user.getFirstName());
        lastNameField.setText(user.getLastName());
        emailField.setText(user.getEmail());
        phoneField.setText(user.getPhone() != null ? user.getPhone() : "");

        sidebarNameLabel.setText(user.getFullName());
        sidebarEmailLabel.setText(user.getEmail());
        ImageUtil.loadAvatar(user.getProfileImage(), sidebarProfileImage);
        ImageUtil.loadAvatar(user.getProfileImage(), profilePreview);

        // 2FA status
        update2FaDisplay(user.isTwoFactorEnabled());

        // Email change warning
        emailField.textProperty().addListener((obs, old, nv) -> {
            boolean changed = !nv.equals(user.getEmail());
            emailWarning.setVisible(changed);
            emailWarning.setManaged(changed);
        });

        // Email Verification Status
        updateEmailVerificationUi(user.isEmailVerified());

        profileMessage.setText("");
        passwordMessage.setText("");
        twoFaMessage.setText("");

        javafx.application.Platform.runLater(() ->
                AnimationUtil.fadeIn(firstNameField.getScene().getRoot(), 400));
    }

    // ── Save profile changes ────────────────────────────────
    @FXML
    private void handleSaveProfile() {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;

        String firstName = InputSanitizer.sanitize(firstNameField.getText().trim());
        String lastName  = InputSanitizer.sanitize(lastNameField.getText().trim());
        String email     = InputSanitizer.sanitize(emailField.getText().trim());
        String phone     = InputSanitizer.sanitize(phoneField.getText().trim());

        if (InputSanitizer.isBlank(firstName) || InputSanitizer.isBlank(lastName) || InputSanitizer.isBlank(email)) {
            profileMessage.setText("❌ Le nom, prénom et l'email sont obligatoires.");
            profileMessage.setStyle("-fx-text-fill: #FF3B5C;");
            return;
        }

        // Strict Validation
        if (!firstName.matches("^[a-zA-ZÀ-ÿ\\s-]+$")) {
            profileMessage.setText("❌ Prénom invalide (lettres uniquement).");
            profileMessage.setStyle("-fx-text-fill: #FF3B5C;");
            return;
        }

        if (!lastName.matches("^[a-zA-ZÀ-ÿ\\s-]+$")) {
            profileMessage.setText("❌ Nom invalide (lettres uniquement).");
            profileMessage.setStyle("-fx-text-fill: #FF3B5C;");
            return;
        }

        if (!InputSanitizer.isValidEmail(email)) {
            profileMessage.setText("❌ Format d'email invalide.");
            profileMessage.setStyle("-fx-text-fill: #FF3B5C;");
            return;
        }

        // Phone Validation (Strict 8 digits)
        if (!phone.matches("^\\d{8}$")) {
            profileMessage.setText("❌ Le téléphone doit contenir exactement 8 chiffres.");
            profileMessage.setStyle("-fx-text-fill: #FF3B5C;");
            return;
        }

        boolean emailChanged = !email.equals(user.getEmail());

        // Check email uniqueness if changed
        if (emailChanged && userDAO.emailExists(email)) {
            profileMessage.setText("❌ Cet email est déjà utilisé.");
            profileMessage.setStyle("-fx-text-fill: #FF3B5C;");
            return;
        }

        user.setFirstName(firstName);
        user.setLastName(lastName);
        user.setEmail(email);
        user.setPhone(phone.isEmpty() ? null : phone);

        if (userDAO.updateProfile(user)) {
            sidebarNameLabel.setText(user.getFullName());
            sidebarEmailLabel.setText(email);

            if (emailChanged) {
                userDAO.setEmailVerified(user.getId(), false);
                user.setEmailVerified(false);
                updateEmailVerificationUi(false);
                profileMessage.setText("✅ Profil mis à jour. Veuillez re-vérifier votre email.");
            } else {
                profileMessage.setText("✅ Profil mis à jour avec succès !");
            }
            profileMessage.setStyle("-fx-text-fill: #00B074;");
        } else {
            profileMessage.setText("❌ Erreur lors de la mise à jour.");
            profileMessage.setStyle("-fx-text-fill: #FF3B5C;");
        }
    }

    // ── Change profile image ────────────────────────────────
    @FXML
    private void handleChangeImage() {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;

        Stage stage = (Stage) profilePreview.getScene().getWindow();
        File file = ImageUtil.chooseImage(stage);
        if (file != null) {
            String path = ImageUtil.saveImage(file);
            user.setProfileImage(path);
            userDAO.updateProfile(user);

            Image image = new Image(file.toURI().toString());
            ImageUtil.setAvatar(image, profilePreview);
            ImageUtil.loadAvatar(path, sidebarProfileImage);
            
            profileMessage.setText("✅ Photo de profil mise à jour !");
            profileMessage.setStyle("-fx-text-fill: #00B074;");
        }
    }

    // ── Change password ─────────────────────────────────────
    @FXML
    private void handleChangePassword() {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;

        String currentPw = currentPasswordField.getText();
        String newPw     = newPasswordField.getText();
        String confirmPw = confirmNewPasswordField.getText();

        if (InputSanitizer.isBlank(currentPw) || InputSanitizer.isBlank(newPw)
                || InputSanitizer.isBlank(confirmPw)) {
            passwordMessage.setText("❌ Veuillez remplir tous les champs.");
            passwordMessage.setStyle("-fx-text-fill: #FF3B5C;");
            return;
        }

        // Verify current password
        if (!currentPw.equals(user.getPasswordHash())) {
            passwordMessage.setText("❌ Mot de passe actuel incorrect.");
            passwordMessage.setStyle("-fx-text-fill: #FF3B5C;");
            return;
        }

        String error = PasswordValidator.validate(newPw);
        if (error != null) {
            passwordMessage.setText("❌ " + error);
            passwordMessage.setStyle("-fx-text-fill: #FF3B5C;");
            return;
        }

        if (!newPw.equals(confirmPw)) {
            passwordMessage.setText("❌ Les mots de passe ne correspondent pas.");
            passwordMessage.setStyle("-fx-text-fill: #FF3B5C;");
            return;
        }

        if (userDAO.updatePassword(user.getId(), newPw)) {
            user.setPasswordHash(newPw);
            passwordMessage.setText("✅ Mot de passe changé avec succès !");
            passwordMessage.setStyle("-fx-text-fill: #00B074;");
            currentPasswordField.clear();
            newPasswordField.clear();
            confirmNewPasswordField.clear();
        } else {
            passwordMessage.setText("❌ Erreur lors du changement.");
            passwordMessage.setStyle("-fx-text-fill: #FF3B5C;");
        }
    }

    // ── Toggle 2FA ──────────────────────────────────────────
    @FXML
    private void handleToggleTwoFa() {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;

        boolean newStatus = !user.isTwoFactorEnabled();
        if (userDAO.setTwoFactorEnabled(user.getId(), newStatus)) {
            user.setTwoFactorEnabled(newStatus);
            update2FaDisplay(newStatus);
            twoFaMessage.setText(newStatus
                    ? "✅ 2FA activé ! Un code sera envoyé à votre email lors de chaque connexion."
                    : "✅ 2FA désactivé.");
            twoFaMessage.setStyle("-fx-text-fill: #00B074;");
        }
    }

    private void update2FaDisplay(boolean enabled) {
        twoFaStatusLabel.setText("Statut : " + (enabled ? "✅ Activé" : "❌ Désactivé"));
        toggleTwoFaBtn.setText(enabled ? "Désactiver 2FA" : "Activer 2FA");
    }

    // ── Navigation ──────────────────────────────────────────
    @FXML
    private void goToDashboard() {
        Stage stage = (Stage) firstNameField.getScene().getWindow();
        User user = SessionManager.getCurrentUser();
        if (user != null && "ADMIN".equals(user.getRole())) {
            SceneSwitcher.switchScene(stage, "/com/espritwallet/view/AdminDashboard.fxml");
        } else {
            SceneSwitcher.switchScene(stage, "/com/espritwallet/view/Dashboard.fxml");
        }
    }

    @FXML
    private void handleLogout() {
        SessionManager.clearSession();
        Stage stage = (Stage) firstNameField.getScene().getWindow();
        SceneSwitcher.switchScene(stage, "/com/espritwallet/view/Login.fxml");
    }

    // ── Email Verification Handler ──────────────────────────
    @FXML
    private void handleVerifyEmail() {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;

        // Generate OTP
        String otp = OtpUtil.generateOtp();
        com.espritwallet.model.OtpCode otpCode = new com.espritwallet.model.OtpCode(
                user.getId(), otp, "EMAIL_VERIFICATION", java.time.LocalDateTime.now().plusMinutes(10));
        otpDAO.save(otpCode);

        // Send Email
        EmailService.sendOtp(user.getEmail(), otp, "EMAIL_VERIFICATION");

        // Navigate to OTP Verification
        SessionManager.setOtpPurpose("EMAIL_VERIFICATION");
        Stage stage = (Stage) verifyEmailBtn.getScene().getWindow();
        SceneSwitcher.switchScene(stage, "/com/espritwallet/view/OtpVerification.fxml");
    }

    private void updateEmailVerificationUi(boolean isVerified) {
        if (isVerified) {
            verifiedBadge.setVisible(true);
            verifiedBadge.setManaged(true);
            unverifiedBadge.setVisible(false);
            unverifiedBadge.setManaged(false);
            verifyEmailBtn.setVisible(false);
            verifyEmailBtn.setManaged(false);
        } else {
            verifiedBadge.setVisible(false);
            verifiedBadge.setManaged(false);
            unverifiedBadge.setVisible(true);
            unverifiedBadge.setManaged(true);
            verifyEmailBtn.setVisible(true);
            verifyEmailBtn.setManaged(true);
        }
    }
}
