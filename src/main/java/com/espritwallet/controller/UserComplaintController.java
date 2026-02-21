package com.espritwallet.controller;

import com.espritwallet.dao.ComplaintDAO;
import com.espritwallet.model.Complaint;
import com.espritwallet.model.User;
import com.espritwallet.utils.SceneSwitcher;
import com.espritwallet.utils.SessionManager;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.time.format.DateTimeFormatter;
import java.util.ResourceBundle;

public class UserComplaintController implements Initializable {

    @FXML private TableView<Complaint> complaintsTable;
    @FXML private TableColumn<Complaint, String> colId;
    @FXML private TableColumn<Complaint, String> colSubject;
    @FXML private TableColumn<Complaint, String> colCategory;
    @FXML private TableColumn<Complaint, String> colPriority;
    @FXML private TableColumn<Complaint, String> colStatus;
    @FXML private TableColumn<Complaint, String> colDate;

    private final ComplaintDAO complaintDAO = new ComplaintDAO();
    private final ObservableList<Complaint> complaintList = FXCollections.observableArrayList();
    private final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;

        // Columns
        colId.setCellValueFactory(cd -> new javafx.beans.property.SimpleStringProperty(String.valueOf(cd.getValue().getId())));
        colSubject.setCellValueFactory(cd -> new javafx.beans.property.SimpleStringProperty(cd.getValue().getTitle()));
        colCategory.setCellValueFactory(cd -> new javafx.beans.property.SimpleStringProperty(cd.getValue().getCategory().name()));
        colPriority.setCellValueFactory(cd -> new javafx.beans.property.SimpleStringProperty(cd.getValue().getPriority().name()));
        colStatus.setCellValueFactory(cd -> new javafx.beans.property.SimpleStringProperty(cd.getValue().getStatus().name()));
        colDate.setCellValueFactory(cd -> new javafx.beans.property.SimpleStringProperty(dtf.format(cd.getValue().getCreatedAt())));

        // Status coloring
        colStatus.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String status, boolean empty) {
                super.updateItem(status, empty);
                if (empty || status == null) { setText(null); setStyle(""); return; }
                setText(status);
                switch (status) {
                    case "PENDING" -> setStyle("-fx-text-fill: #D69E2E; -fx-font-weight: bold;"); // Orange
                    case "IN_REVIEW" -> setStyle("-fx-text-fill: #3182CE; -fx-font-weight: bold;"); // Blue
                    case "RESOLVED" -> setStyle("-fx-text-fill: #38A169; -fx-font-weight: bold;"); // Green
                    case "REJECTED" -> setStyle("-fx-text-fill: #E53E3E; -fx-font-weight: bold;"); // Red
                    default -> setStyle("");
                }
            }
        });

        complaintsTable.setItems(complaintList);
        refreshData();
    }

    private void refreshData() {
        User user = SessionManager.getCurrentUser();
        if (user != null) {
            complaintList.setAll(complaintDAO.findByUser(user.getId()));
        }
    }

    @FXML
    private void handleNewComplaint() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/espritwallet/view/ComplaintFormView.fxml"));
            Parent root = loader.load();
            
            // Pass null for new complaint
            ComplaintFormController controller = loader.getController();
            controller.setComplaint(null); 

            Stage stage = new Stage();
            stage.setTitle("Nouvelle Réclamation");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();
            
            refreshData(); // Refresh after close

        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible d'ouvrir le formulaire.");
        }
    }

    @FXML
    private void handleViewDetails() {
        Complaint selected = complaintsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Attention", "Sélectionnez une réclamation.");
            return;
        }

        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/espritwallet/view/ComplaintDetailsView.fxml"));
            Parent root = loader.load();

            ComplaintDetailsController controller = loader.getController();
            controller.setComplaint(selected);

            Stage stage = new Stage();
            stage.setTitle("Détails de la Réclamation #" + selected.getId());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();

            refreshData(); // Refresh in case status changed or whatever

        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible d'ouvrir les détails.");
        }
    }

    @FXML
    private void handleDelete() {
        Complaint selected = complaintsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Attention", "Sélectionnez une réclamation à supprimer.");
            return;
        }

        if (selected.getStatus() != Complaint.Status.PENDING) {
            showAlert(Alert.AlertType.ERROR, "Erreur", "Seules les réclamations en attente peuvent être supprimées.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmer la suppression");
        confirm.setHeaderText("Supprimer la réclamation #" + selected.getId() + " ?");
        confirm.setContentText("Cette action est irréversible.");

        confirm.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                if (complaintDAO.delete(selected.getId())) {
                    refreshData();
                    showAlert(Alert.AlertType.INFORMATION, "Succès", "Réclamation supprimée.");
                } else {
                    showAlert(Alert.AlertType.ERROR, "Erreur", "Échec de la suppression.");
                }
            }
        });
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
