package com.espritwallet.controller;

import com.espritwallet.dao.OtpDAO;
import com.espritwallet.dao.UserDAO;
import com.espritwallet.model.OtpCode;
import com.espritwallet.model.User;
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
 * OtpVerificationController – Handles OTP code verification for:
 * - Email verification (after sign-up)
 * - Two-factor authentication (on login)
 */
public class OtpVerificationController implements Initializable {

    @FXML private TextField otpField;
    @FXML private Label infoLabel;
    @FXML private Label errorLabel;
    @FXML private Label successLabel;
    @FXML private Button verifyBtn;
    @FXML private Hyperlink resendLink;
    @FXML private Hyperlink backLink;

    private final OtpDAO otpDAO = new OtpDAO();
    private final UserDAO userDAO = new UserDAO();

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        errorLabel.setText("");
        successLabel.setText("");

        User user = SessionManager.getCurrentUser();
        String purpose = SessionManager.getOtpPurpose();

        if (user != null) {
            String maskedEmail = maskEmail(user.getEmail());
            if ("LOGIN_2FA".equals(purpose)) {
                infoLabel.setText("Un code 2FA a été envoyé à " + maskedEmail);
            } else {
                infoLabel.setText("Un code de vérification a été envoyé à " + maskedEmail);
            }
        }

        javafx.application.Platform.runLater(() -> {
            if (verifyBtn.getScene() != null) {
                AnimationUtil.fadeIn(verifyBtn.getScene().getRoot(), 500);
            }
        });
    }

    // ── Verify OTP ──────────────────────────────────────────
    @FXML
    private void handleVerify() {
        String code = otpField.getText().trim();
        if (code.isEmpty() || code.length() != 6) {
            showError("Veuillez entrer un code à 6 chiffres.");
            return;
        }

        User user = SessionManager.getCurrentUser();
        String purpose = SessionManager.getOtpPurpose();
        if (user == null || purpose == null) {
            showError("Session expirée. Veuillez vous reconnecter.");
            return;
        }

        // Verify OTP in database
        OtpCode otp = otpDAO.verify(user.getId(), code, purpose);
        if (otp == null) {
            showError("Code invalide ou expiré.");
            AnimationUtil.scalePop(errorLabel);
            return;
        }

        // Mark OTP as used
        otpDAO.markUsed(otp.getId());

        if ("EMAIL_VERIFICATION".equals(purpose)) {
            // Activate user email
            userDAO.setEmailVerified(user.getId(), true);
            user.setEmailVerified(true);
            successLabel.setText("✅ Email vérifié avec succès !");

            // Show success then navigate to Dashboard
            javafx.animation.PauseTransition pause =
                    new javafx.animation.PauseTransition(javafx.util.Duration.seconds(1.5));
            pause.setOnFinished(e -> {
                Stage stage = (Stage) verifyBtn.getScene().getWindow();
                if ("ADMIN".equals(user.getRole())) {
                    SceneSwitcher.switchScene(stage, "/com/espritwallet/view/AdminDashboard.fxml");
                } else {
                    SceneSwitcher.switchScene(stage, "/com/espritwallet/view/Dashboard.fxml");
                }
            });
            pause.play();

        } else if ("LOGIN_2FA".equals(purpose)) {
            // 2FA verified – proceed to dashboard
            LoginAttemptTracker.resetAttempts(user.getEmail());
            successLabel.setText("✅ Vérification réussie !");

            javafx.animation.PauseTransition pause =
                    new javafx.animation.PauseTransition(javafx.util.Duration.seconds(1));
            pause.setOnFinished(e -> {
                Stage stage = (Stage) verifyBtn.getScene().getWindow();
                if (user.isAdmin()) {
                    SceneSwitcher.switchScene(stage, "/com/espritwallet/view/AdminDashboard.fxml");
                } else {
                    SceneSwitcher.switchScene(stage, "/com/espritwallet/view/Dashboard.fxml");
                }
            });
            pause.play();
        }
    }

    // ── Resend OTP ──────────────────────────────────────────
    @FXML
    private void handleResend() {
        User user = SessionManager.getCurrentUser();
        String purpose = SessionManager.getOtpPurpose();
        if (user == null || purpose == null) {
            showError("Session expirée.");
            return;
        }

        String otp = OtpUtil.generateOtp();
        OtpCode otpCode = new OtpCode(user.getId(), otp, purpose,
                LocalDateTime.now().plusMinutes(10));
        otpDAO.invalidateAll(user.getId(), purpose);
        otpDAO.save(otpCode);

        EmailService.sendOtp(user.getEmail(), otp, purpose);
        successLabel.setText("📧 Nouveau code envoyé !");
        errorLabel.setText("");
    }

    // ── Back to Login ───────────────────────────────────────
    @FXML
    private void goToLogin() {
        SessionManager.clearSession();
        Stage stage = (Stage) backLink.getScene().getWindow();
        SceneSwitcher.switchScene(stage, "/com/espritwallet/view/Login.fxml");
    }

    // ── Mask email for display ──────────────────────────────
    private String maskEmail(String email) {
        int atIndex = email.indexOf('@');
        if (atIndex <= 2) return email;
        return email.substring(0, 2) + "****" + email.substring(atIndex);
    }

    private void showError(String msg) {
        errorLabel.setText(msg);
        successLabel.setText("");
    }
}
