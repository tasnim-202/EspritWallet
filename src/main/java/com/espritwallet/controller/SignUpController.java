package com.espritwallet.controller;

import com.espritwallet.dao.OtpDAO;
import com.espritwallet.dao.UserDAO;
import com.espritwallet.model.OtpCode;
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
import java.time.LocalDateTime;
import java.util.ResourceBundle;

/**
 * SignUpController – Registration with full_name, phone, strong password,
 * profile image upload, and OTP email verification.
 */
public class SignUpController implements Initializable {

    @FXML private TextField firstNameField;
    @FXML private TextField lastNameField;
    @FXML private TextField emailField;
    @FXML private TextField phoneField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private ImageView profilePreview;
    @FXML private Label avatarPlaceholder;
    @FXML private Label errorLabel;
    @FXML private Button registerBtn;
    @FXML private Hyperlink loginLink;

    private final UserDAO userDAO = new UserDAO();
    private final OtpDAO otpDAO = new OtpDAO();
    private String selectedImagePath = null;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        errorLabel.setText("");
        javafx.application.Platform.runLater(() -> {
            if (registerBtn.getScene() != null) {
                AnimationUtil.fadeIn(registerBtn.getScene().getRoot(), 500);
            }
        });
        
        // Clip avatar to circle (optional here, as setAvatar will do it, 
        // but nice for initial placeholder if we had one)
        ImageUtil.clipToCircle(profilePreview);
    }

    // ── Choose profile image ────────────────────────────────
    @FXML
    private void handleChooseImage() {
        Stage stage = (Stage) registerBtn.getScene().getWindow();
        File file = ImageUtil.chooseImage(stage);
        if (file != null) {
            Image image = new Image(file.toURI().toString());
            ImageUtil.setAvatar(image, profilePreview);
            avatarPlaceholder.setVisible(false);
            selectedImagePath = ImageUtil.saveImage(file);
        }
    }

    // ── Register handler ────────────────────────────────────
    @FXML
    private void handleRegister() {
        String firstName = InputSanitizer.sanitize(firstNameField.getText().trim());
        String lastName  = InputSanitizer.sanitize(lastNameField.getText().trim());
        String email     = InputSanitizer.sanitize(emailField.getText().trim());
        String phone     = InputSanitizer.sanitize(phoneField.getText().trim());
        String password  = passwordField.getText();
        String confirm   = confirmPasswordField.getText();

        // ── Validation ──────────────────────────────────────
        // ── Strict Validation ───────────────────────────────
        if (InputSanitizer.isBlank(firstName) || InputSanitizer.isBlank(lastName) || InputSanitizer.isBlank(email)
                || InputSanitizer.isBlank(password) || InputSanitizer.isBlank(confirm)) {
            showError("Veuillez remplir tous les champs obligatoires.");
            return;
        }

        // Name Validation (Letters only)
        if (!firstName.matches("^[a-zA-ZÀ-ÿ\\s-]+$")) {
            showError("Prénom invalide (lettres uniquement).");
            return;
        }
        if (!lastName.matches("^[a-zA-ZÀ-ÿ\\s-]+$")) {
            showError("Nom invalide (lettres uniquement).");
            return;
        }

        // Email Validation
        if (!InputSanitizer.isValidEmail(email)) {
            showError("Format d'email invalide.");
            return;
        }

        // Phone Validation (Strict 8 digits)
        if (!phone.matches("^\\d{8}$")) {
            showError("Le téléphone doit contenir exactement 8 chiffres.");
            return;
        }

        // Strong password validation
        String passwordError = PasswordValidator.validate(password);
        if (passwordError != null) {
            showError(passwordError);
            return;
        }

        if (!password.equals(confirm)) {
            showError("Les mots de passe ne correspondent pas.");
            return;
        }

        if (userDAO.emailExists(email)) {
            showError("Cet email est déjà utilisé.");
            return;
        }

        // ── Create user (unverified) ────────────────────────
        User user = new User(firstName, lastName, email, password,
                phone.isEmpty() ? null : phone, "USER");
        user.setProfileImage(selectedImagePath);
        user.setEmailVerified(false);
        
        // Auto-generate IBAN for new users
        user.setIban(IbanUtil.generateIban());
        user.setBankId(1); // Esprit Bank by default
        user.setBalance(0.0);
        user.setRevenu(0.0);

        boolean success = userDAO.register(user);
        if (!success) {
            showError("Erreur lors de l'inscription. Veuillez réessayer.");
            return;
        }

        // ── Generate OTP for email verification ─────────────
        String otp = OtpUtil.generateOtp();
        OtpCode otpCode = new OtpCode(user.getId(), otp, "EMAIL_VERIFICATION",
                LocalDateTime.now().plusMinutes(10));
        otpDAO.save(otpCode);

        // Send OTP via PHP Mailer
        EmailService.sendOtp(email, otp, "EMAIL_VERIFICATION");

        // Navigate to OTP verification screen
        SessionManager.setCurrentUser(user);
        SessionManager.setOtpPurpose("EMAIL_VERIFICATION");

        Stage stage = (Stage) registerBtn.getScene().getWindow();
        SceneSwitcher.switchScene(stage, "/com/espritwallet/view/OtpVerification.fxml");
    }

    // ── Navigate to Login screen ────────────────────────────
    @FXML
    private void goToLogin() {
        Stage stage = (Stage) loginLink.getScene().getWindow();
        SceneSwitcher.switchScene(stage, "/com/espritwallet/view/Login.fxml");
    }

    private void showError(String msg) {
        errorLabel.setText(msg);
        AnimationUtil.scalePop(errorLabel);
    }
}
