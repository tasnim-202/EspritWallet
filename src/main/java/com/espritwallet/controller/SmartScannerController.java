package com.espritwallet.controller;

import com.espritwallet.utils.AnimationUtil;
import javafx.animation.TranslateTransition;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Rectangle;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.time.LocalDate;

import com.espritwallet.service.ScannerService;
import java.util.Map;
import java.util.function.Consumer;

public class SmartScannerController {

    @FXML private ImageView chequePreview;
    @FXML private StackPane scannerContainer;
    @FXML private VBox uploadPrompt;
    @FXML private Rectangle scanLine;
    
    @FXML private TextField extractedAmount;
    @FXML private TextField extractedIban;
    @FXML private DatePicker extractedDate;
    
    @FXML private VBox bankInfoBox;
    @FXML private ImageView bankLogo;
    @FXML private Label bankName;

    private File selectedFile;
    private final ScannerService scannerService = new ScannerService();
    private Consumer<Map<String, String>> onDataConfirmed;

    @FXML
    public void initialize() {
        extractedDate.setValue(LocalDate.now().plusMonths(3));
    }

    public void setOnDataConfirmed(Consumer<Map<String, String>> callback) {
        this.onDataConfirmed = callback;
    }

    @FXML
    private void handleUpload() {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Sélectionner un chèque");
        fileChooser.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("Images", "*.png", "*.jpg", "*.jpeg")
        );
        
        selectedFile = fileChooser.showOpenDialog(scannerContainer.getScene().getWindow());
        
        if (selectedFile != null) {
            Image image = new Image(selectedFile.toURI().toString());
            chequePreview.setImage(image);
            uploadPrompt.setVisible(false);
            startScanAnimation();
            processImage();
        }
    }

    private void startScanAnimation() {
        scanLine.setVisible(true);
        TranslateTransition transition = new TranslateTransition(Duration.seconds(2), scanLine);
        transition.setFromY(-125);
        transition.setToY(125);
        transition.setCycleCount(2);
        transition.setAutoReverse(true);
        transition.setOnFinished(e -> scanLine.setVisible(false));
        transition.play();
    }

    private void processImage() {
        if (selectedFile == null) return;
        
        new Thread(() -> {
            // 1. OCR Extraction
            Map<String, String> ocrResults = scannerService.extractChequeData(selectedFile);
            
            // 2. IBAN Validation & Bank Info
            String iban = ocrResults.get("iban");
            Map<String, String> bankDetails = scannerService.validateIban(iban);
            
            javafx.application.Platform.runLater(() -> {
                extractedAmount.setText(ocrResults.getOrDefault("amount", ""));
                extractedIban.setText(iban);
                
                try {
                    String dateStr = ocrResults.get("date");
                    if (dateStr != null) {
                        extractedDate.setValue(LocalDate.parse(dateStr));
                    }
                } catch (Exception e) {
                   System.err.println("Date parse failed: " + e.getMessage());
                }

                if ("true".equals(bankDetails.get("valid"))) {
                    bankInfoBox.setVisible(true);
                    bankName.setText(bankDetails.get("bank_name"));
                    if (bankDetails.containsKey("logo_url")) {
                        bankLogo.setImage(new Image(bankDetails.get("logo_url"), true));
                    }
                }
            });
        }).start();
    }

    @FXML
    private void handleConfirm() {
        if (onDataConfirmed != null) {
            Map<String, String> data = Map.of(
                "amount", extractedAmount.getText(),
                "iban", extractedIban.getText(),
                "date", extractedDate.getValue().toString()
            );
            onDataConfirmed.accept(data);
        }
        close();
    }

    @FXML
    private void handleCancel() {
        close();
    }

    private void close() {
        Stage stage = (Stage) scannerContainer.getScene().getWindow();
        stage.close();
    }
}
