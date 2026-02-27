package com.espritwallet.controller;

import com.espritwallet.dao.UserDAO;
import com.espritwallet.model.User;
import javafx.application.Platform;
import javafx.stage.Stage;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.image.ImageView;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;

/**
 * Face Registration Controller — delegates to a Python script for capture and
 * training.
 * The Python script opens its own OpenCV camera window.
 */
public class FaceRegistrationController {

    @FXML
    private ImageView cameraFeed;
    @FXML
    private Label statusLabel;
    @FXML
    private ProgressBar captureProgress;
    @FXML
    private Button captureBtn;
    @FXML
    private Button finishBtn;

    private User currentUser;
    private Process pythonProcess;

    public void initData(User user) {
        this.currentUser = user;
        startPythonRegistration();
    }

    private void startPythonRegistration() {
        // Disable buttons — Python handles everything
        Platform.runLater(() -> {
            if (captureBtn != null)
                captureBtn.setDisable(true);
            if (finishBtn != null)
                finishBtn.setDisable(true);
            statusLabel.setText("🔄 Lancement de l'enregistrement facial...");
        });

        new Thread(() -> {
            try {
                String projectRoot = findProjectRoot();
                String scriptPath = projectRoot + File.separator + "scripts" + File.separator + "face_register.py";
                String cascadePath = projectRoot + File.separator + "haarcascade_frontalface_alt.xml";

                String pythonPath = "C:\\Program Files\\Python312\\python.exe";
                ProcessBuilder pb = new ProcessBuilder(pythonPath, scriptPath,
                        String.valueOf(currentUser.getId()), cascadePath);
                pb.directory(new File(projectRoot));
                pb.redirectErrorStream(true);

                pythonProcess = pb.start();

                Platform.runLater(() -> {
                    statusLabel.setText("📷 Fenêtre caméra ouverte. Regardez directement la caméra.");
                });

                BufferedReader reader = new BufferedReader(new InputStreamReader(pythonProcess.getInputStream()));
                String line;
                String lastLine = "";
                while ((line = reader.readLine()) != null) {
                    System.out.println("[Python Reg] " + line);
                    lastLine = line;

                    if (line.startsWith("INFO:")) {
                        String info = line.substring(5);
                        Platform.runLater(() -> statusLabel.setText("ℹ️ " + info));
                    }
                }

                int exitCode = pythonProcess.waitFor();

                if (exitCode == 0 && lastLine.startsWith("REGISTERED:")) {
                    String modelPath = lastLine.substring("REGISTERED:".length());

                    // Update database
                    UserDAO userDAO = new UserDAO();
                    if (userDAO.updateFaceModelPath(currentUser.getId(), modelPath)) {
                        currentUser.setFaceModelPath(modelPath);
                        Platform.runLater(() -> {
                            statusLabel.setText("✅ Modèle facial enregistré avec succès !");
                            statusLabel.setStyle("-fx-text-fill: #2ecc71;");
                            if (captureProgress != null)
                                captureProgress.setProgress(1.0);

                            // Close window after delay
                            new Thread(() -> {
                                try {
                                    Thread.sleep(2000);
                                } catch (InterruptedException ignored) {
                                }
                                Platform.runLater(() -> {
                                    ((Stage) statusLabel.getScene().getWindow()).close();
                                });
                            }).start();
                        });
                    } else {
                        Platform.runLater(() -> {
                            statusLabel.setText("❌ Erreur lors de l'enregistrement en base de données.");
                            statusLabel.setStyle("-fx-text-fill: #e74c3c;");
                        });
                    }
                } else {
                    Platform.runLater(() -> {
                        statusLabel.setText("❌ Enregistrement annulé ou échoué.");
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
        // The previous check for pom.xml is removed to simplify and rely solely on
        // user.dir
        // as the most common and reliable indicator for the project root when running
        // from IDEs or build tools.
        // This avoids potential issues with varying project structures or build
        // environments.
        return currentDir;
    }

    @FXML
    private void handleCapture() {
        // No-op — Python handles auto-capture
    }

    @FXML
    private void handleFinish() {
        // No-op — Python handles training
    }
}
