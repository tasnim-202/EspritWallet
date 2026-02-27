package com.espritwallet.controller;

import com.espritwallet.dao.OtpDAO;
import com.espritwallet.dao.UserDAO;
import com.espritwallet.model.OtpCode;
import com.espritwallet.model.User;
import com.espritwallet.security.InputSanitizer;
import com.espritwallet.security.LoginAttemptTracker;
import com.espritwallet.utils.*;

import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.net.URL;
import java.time.LocalDateTime;
import java.util.ResourceBundle;

/**
 * LoginController – Handles authentication with lockout,
 * email verification check, 2FA redirect, and role-based navigation.
 */
public class LoginController implements Initializable {

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;
    @FXML private Button loginBtn;
    @FXML private Hyperlink signUpLink;

    private final UserDAO userDAO = new UserDAO();
    private final OtpDAO otpDAO = new OtpDAO();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        errorLabel.setText("");
        javafx.application.Platform.runLater(() -> {
            if (loginBtn.getScene() != null) {
                AnimationUtil.fadeIn(loginBtn.getScene().getRoot(), 500);
            }
        });
    }

    // ── Login handler ───────────────────────────────────────
    @FXML
    private void handleLogin() {
        String email = InputSanitizer.sanitize(emailField.getText().trim());
        String password = passwordField.getText();

        // Basic validation
        if (InputSanitizer.isBlank(email) || InputSanitizer.isBlank(password)) {
            showError("Veuillez remplir tous les champs.");
            return;
        }

        if (!InputSanitizer.isValidEmail(email)) {
            showError("Format d'email invalide.");
            return;
        }

        // Check lockout
        if (LoginAttemptTracker.isLocked(email)) {
            long mins = LoginAttemptTracker.getRemainingLockMinutes(email);
            showError("Compte verrouillé. Réessayez dans " + mins + " min.");
            return;
        }

        // Authenticate
        User user = userDAO.login(email, password);
        if (user == null) {
            LoginAttemptTracker.recordFailure(email);
            int remaining = LoginAttemptTracker.getRemainingAttempts(email);
            if (remaining <= 0) {
                showError("Compte verrouillé après trop de tentatives (15 min).");
            } else {
                showError("Identifiants incorrects. " + remaining + " tentative(s) restante(s).");
            }
            AnimationUtil.scalePop(errorLabel);
            return;
        }

        // Check account suspended
        if ("SUSPENDED".equals(user.getAccountStatus())) {
            showError("Votre compte est suspendu. Contactez l'administrateur.");
            return;
        }

        // Check email verification
        if (!user.isEmailVerified()) {
            // Send OTP and redirect to verification
            sendOtpAndRedirect(user, "EMAIL_VERIFICATION");
            return;
        }

        // Check 2FA (OTP)
        if (user.isTwoFactorEnabled()) {
            sendOtpAndRedirect(user, "LOGIN_2FA");
            return;
        }

        // Check Facial Recognition 2FA (Requirement)
        if (user.getFaceModelPath() != null && !user.getFaceModelPath().trim().isEmpty()) {
            redirectToFaceVerification(user);
            return;
        }

        // Success: clear attempts and navigate based on role
        LoginAttemptTracker.resetAttempts(email);
        SessionManager.setCurrentUser(user);
        navigateByRole(user);
    }

    private void redirectToFaceVerification(User user) {
        Stage stage = (Stage) loginBtn.getScene().getWindow();
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/com/espritwallet/view/FaceVerificationView.fxml"));
            javafx.scene.Parent root = loader.load();
            
            FaceVerificationController controller = loader.getController();
            controller.initData(user);
            
            stage.setScene(new javafx.scene.Scene(root));
        } catch (java.io.IOException e) {
            e.printStackTrace();
            showError("Erreur lors du chargement de la vérification faciale.");
        }
    }

    // ── Send OTP and redirect to OTP screen ─────────────────
    private void sendOtpAndRedirect(User user, String purpose) {
        String otp = OtpUtil.generateOtp();
        OtpCode otpCode = new OtpCode(user.getId(), otp, purpose,
                LocalDateTime.now().plusMinutes(10));

        otpDAO.invalidateAll(user.getId(), purpose);
        otpDAO.save(otpCode);

        // Send email via PHP Mailer (async-friendly, but we do it inline)
        boolean sent = EmailService.sendOtp(user.getEmail(), otp, purpose);

        // Store user temporarily in session for OTP screen
        SessionManager.setCurrentUser(user);
        SessionManager.setOtpPurpose(purpose);

        Stage stage = (Stage) loginBtn.getScene().getWindow();
        SceneSwitcher.switchScene(stage, "/com/espritwallet/view/OtpVerification.fxml");
    }

    // ── Navigate by role ────────────────────────────────────
    private void navigateByRole(User user) {
        Stage stage = (Stage) loginBtn.getScene().getWindow();
        if (user.isAdmin()) {
            SceneSwitcher.switchScene(stage, "/com/espritwallet/view/AdminDashboard.fxml");
        } else {
            SceneSwitcher.switchScene(stage, "/com/espritwallet/view/Dashboard.fxml");
        }
    }

    // ── Navigate to Sign-Up ─────────────────────────────────
    @FXML
    private void goToSignUp() {
        Stage stage = (Stage) signUpLink.getScene().getWindow();
        SceneSwitcher.switchScene(stage, "/com/espritwallet/view/SignUp.fxml");
    }

    @FXML
    private void handleForgotPassword() {
        Stage stage = (Stage) loginBtn.getScene().getWindow();
        SceneSwitcher.switchScene(stage, "/com/espritwallet/view/ForgotPassword.fxml");
    }

    private void showError(String msg) {
        errorLabel.setText(msg);
    }
}
