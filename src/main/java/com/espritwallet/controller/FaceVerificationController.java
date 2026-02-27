package com.espritwallet.controller;

import com.espritwallet.model.User;
import com.espritwallet.utils.SceneSwitcher;
import com.espritwallet.utils.SessionManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.image.ImageView;
import javafx.stage.Stage;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;

/**
 * Face Verification Controller — delegates face detection to a Python script
 * which uses cv2 natively (much more reliable than Java OpenCV bindings).
 * 
 * The Python script opens its own camera window with green rectangle and
 * exits with code 0 (VERIFIED) or 1 (FAILED).
 */
public class FaceVerificationController {

    @FXML
    private ImageView cameraFeed;
    @FXML
    private Label statusLabel;
    @FXML
    private Label attemptsLabel;

    private User loggedUser;
    private Process pythonProcess;

    public void initData(User user) {
        this.loggedUser = user;
        System.out.println("=== Face Verification Init (Python mode) ===");
        System.out.println("User: " + user.getEmail());
        System.out.println("Model path: " + user.getFaceModelPath());

        // Start Python verification in a background thread
        startPythonVerification();
    }

    private void startPythonVerification() {
        Platform.runLater(() -> {
            statusLabel.setText("🔄 Lancement de la vérification faciale...");
            statusLabel.setStyle("-fx-text-fill: #3498db;");
            if (attemptsLabel != null) {
                attemptsLabel.setText("Une fenêtre OpenCV va s'ouvrir avec la caméra.");
            }
        });

        new Thread(() -> {
            try {
                // Build the command
                String projectRoot = findProjectRoot();
                String scriptPath = projectRoot + File.separator + "scripts" + File.separator + "face_verify.py";
                String cascadePath = projectRoot + File.separator + "haarcascade_frontalface_alt.xml";
                String modelDir = loggedUser.getFaceModelPath();

                // If model dir is relative, make it absolute from project root
                File modelFile = new File(modelDir);
                if (!modelFile.isAbsolute()) {
                    modelDir = projectRoot + File.separator + modelDir;
                }

                System.out.println("Script: " + scriptPath);
                System.out.println("Cascade: " + cascadePath);
                System.out.println("Model: " + modelDir);

                String pythonPath = "C:\\Program Files\\Python312\\python.exe";
                ProcessBuilder pb = new ProcessBuilder(pythonPath, scriptPath, modelDir, cascadePath);
                pb.directory(new File(projectRoot));
                pb.redirectErrorStream(true);

                pythonProcess = pb.start();

                Platform.runLater(() -> {
                    statusLabel.setText("📷 Vérification en cours... Regardez la fenêtre caméra.");
                    statusLabel.setStyle("-fx-text-fill: #2980b9;");
                });

                // Read output
                BufferedReader reader = new BufferedReader(new InputStreamReader(pythonProcess.getInputStream()));
                String line;
                String lastLine = "";
                while ((line = reader.readLine()) != null) {
                    System.out.println("[Python] " + line);
                    lastLine = line;

                    // Update status with Python's info messages
                    if (line.startsWith("INFO:")) {
                        String info = line.substring(5);
                        Platform.runLater(() -> statusLabel.setText("ℹ️ " + info));
                    }
                }

                int exitCode = pythonProcess.waitFor();
                System.out.println("Python exit code: " + exitCode);

                if (exitCode == 0 && lastLine.contains("VERIFIED")) {
                    // SUCCESS!
                    Platform.runLater(() -> {
                        statusLabel.setText("✅ Visage vérifié ! Accès autorisé.");
                        statusLabel.setStyle("-fx-text-fill: #2ecc71;");

                        // Navigate to dashboard after a short delay
                        new Thread(() -> {
                            try {
                                Thread.sleep(1000);
                            } catch (InterruptedException ignored) {
                            }
                            Platform.runLater(this::navigateToDashboard);
                        }).start();
                    });
                } else {
                    // FAILED
                    Platform.runLater(() -> {
                        statusLabel.setText("❌ Vérification échouée. Visage non reconnu.");
                        statusLabel.setStyle("-fx-text-fill: #e74c3c;");
                    });
                }

            } catch (Exception e) {
                e.printStackTrace();
                Platform.runLater(() -> {
                    statusLabel.setText("❌ Erreur: " + e.getMessage());
                    statusLabel.setStyle("-fx-text-fill: #e74c3c;");
                });
            }
        }).start();
    }

    private String findProjectRoot() {
        // Use user.dir as the most reliable source if started from root
        String currentDir = System.getProperty("user.dir");
        if (new File(currentDir, "pom.xml").exists()) {
            return currentDir;
        }

        // Final fallback: just use user.dir and hope for the best
        return currentDir;
    }

    private void navigateToDashboard() {
        SessionManager.setCurrentUser(loggedUser);
        Stage stage = (Stage) statusLabel.getScene().getWindow();
        if (loggedUser.isAdmin()) {
            SceneSwitcher.switchScene(stage, "/com/espritwallet/view/AdminDashboard.fxml");
        } else {
            SceneSwitcher.switchScene(stage, "/com/espritwallet/view/Dashboard.fxml");
        }
    }

    @FXML
    private void handleBackToLogin() {
        // Kill the python process if running
        if (pythonProcess != null && pythonProcess.isAlive()) {
            pythonProcess.destroyForcibly();
        }
        Stage stage = (Stage) statusLabel.getScene().getWindow();
        SceneSwitcher.switchScene(stage, "/com/espritwallet/view/Login.fxml");
    }
}
