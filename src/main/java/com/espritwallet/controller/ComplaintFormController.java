package com.espritwallet.controller;

import com.espritwallet.dao.ComplaintDAO;
import com.espritwallet.model.Complaint;
import com.espritwallet.model.User;
import com.espritwallet.utils.SessionManager;

import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.*;
import javafx.stage.Stage;

import java.net.URL;
import java.util.ResourceBundle;

public class ComplaintFormController implements Initializable {

    @FXML private ComboBox<Complaint.Category> categoryCombo;
    @FXML private ComboBox<Complaint.Priority> priorityCombo;
    @FXML private TextField titleField;
    @FXML private TextArea descArea;

    private final ComplaintDAO complaintDAO = new ComplaintDAO();
    private Runnable onSaveCallback;

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        categoryCombo.setItems(FXCollections.observableArrayList(Complaint.Category.values()));
        priorityCombo.setItems(FXCollections.observableArrayList(Complaint.Priority.values()));

        categoryCombo.setValue(Complaint.Category.Other);
        priorityCombo.setValue(Complaint.Priority.MEDIUM);
    }

    public void setOnSave(Runnable onSaveCallback) {
        this.onSaveCallback = onSaveCallback;
    }

    public void setComplaint(Complaint complaint) {
        // Edit mode logic if needed, but for now just create new
        if (complaint != null) {
            categoryCombo.setValue(complaint.getCategory());
            priorityCombo.setValue(complaint.getPriority());
            titleField.setText(complaint.getTitle());
            descArea.setText(complaint.getDescription());
        }
    }

    @FXML
    private void handleSubmit() {
        String title = titleField.getText().trim();
        String desc = descArea.getText().trim();

        if (title.isEmpty() || desc.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Champs manquants", "Le sujet et la description sont obligatoires.");
            return;
        }

        User user = SessionManager.getCurrentUser();
        if (user == null) return;

        Complaint complaint = new Complaint(
            user.getId(),
            categoryCombo.getValue(),
            title,
            desc,
            priorityCombo.getValue()
        );

        if (complaintDAO.create(complaint)) {
            // Optional: Show success
            if (onSaveCallback != null) onSaveCallback.run();
            closeWindow();
        } else {
            showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible d'envoyer la réclamation.");
        }
    }

    @FXML
    private void handleCancel() {
        closeWindow();
    }

    private void closeWindow() {
        Stage stage = (Stage) titleField.getScene().getWindow();
        stage.close();
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
