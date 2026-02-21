package com.espritwallet.controller;

import com.espritwallet.dao.ComplaintDAO;
import com.espritwallet.model.Complaint;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.collections.transformation.SortedList;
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

public class AdminComplaintsController implements Initializable {

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    
    @FXML private TableView<Complaint> complaintsTable;
    @FXML private TableColumn<Complaint, String> colId;
    @FXML private TableColumn<Complaint, String> colUser;
    @FXML private TableColumn<Complaint, String> colSubject;
    @FXML private TableColumn<Complaint, String> colCategory;
    @FXML private TableColumn<Complaint, String> colPriority;
    @FXML private TableColumn<Complaint, String> colStatus;
    @FXML private TableColumn<Complaint, String> colDate;

    private final ComplaintDAO complaintDAO = new ComplaintDAO();
    private final ObservableList<Complaint> complaintList = FXCollections.observableArrayList();
    private FilteredList<Complaint> filteredList;
    private final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @Override
    public void initialize(URL url, ResourceBundle rb) {
        // Filters
        statusFilter.setItems(FXCollections.observableArrayList("Tous", "PENDING", "IN_REVIEW", "RESOLVED", "REJECTED"));
        statusFilter.setValue("Tous");

        // Columns
        colId.setCellValueFactory(cd -> new javafx.beans.property.SimpleStringProperty(String.valueOf(cd.getValue().getId())));
        colUser.setCellValueFactory(cd -> new javafx.beans.property.SimpleStringProperty(cd.getValue().getUserName()));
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
                    case "PENDING" -> setStyle("-fx-text-fill: #D69E2E; -fx-font-weight: bold;"); 
                    case "IN_REVIEW" -> setStyle("-fx-text-fill: #3182CE; -fx-font-weight: bold;"); 
                    case "RESOLVED" -> setStyle("-fx-text-fill: #38A169; -fx-font-weight: bold;"); 
                    case "REJECTED" -> setStyle("-fx-text-fill: #E53E3E; -fx-font-weight: bold;"); 
                    default -> setStyle("");
                }
            }
        });
        
        // Priority coloring (optional)
        colPriority.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String priority, boolean empty) {
                super.updateItem(priority, empty);
                if (empty || priority == null) { setText(null); setStyle(""); return; }
                setText(priority);
                if ("HIGH".equals(priority)) setStyle("-fx-text-fill: #E53E3E; -fx-font-weight: bold;");
            }
        });

        // Filtering
        filteredList = new FilteredList<>(complaintList, p -> true);
        searchField.textProperty().addListener((observable, oldValue, newValue) -> updateFilter());
        statusFilter.valueProperty().addListener((observable, oldValue, newValue) -> updateFilter());

        SortedList<Complaint> sortedData = new SortedList<>(filteredList);
        sortedData.comparatorProperty().bind(complaintsTable.comparatorProperty());
        complaintsTable.setItems(sortedData);

        refreshData();
    }

    private void updateFilter() {
        String search = searchField.getText().toLowerCase();
        String status = statusFilter.getValue();

        filteredList.setPredicate(c -> {
            boolean matchesSearch = search.isEmpty() || 
                                    c.getTitle().toLowerCase().contains(search) || 
                                    c.getUserName().toLowerCase().contains(search);
            
            boolean matchesStatus = "Tous".equals(status) || c.getStatus().name().equals(status);

            return matchesSearch && matchesStatus;
        });
    }

    private void refreshData() {
        complaintList.setAll(complaintDAO.findAll());
    }

    @FXML
    private void handleReset() {
        searchField.clear();
        statusFilter.setValue("Tous");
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
            controller.setComplaint(selected); // This will enable admin controls automatically

            Stage stage = new Stage();
            stage.setTitle("Gestion Réclamation #" + selected.getId());
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.showAndWait();

            refreshData(); // Refresh after changes

        } catch (IOException e) {
            e.printStackTrace();
            showAlert(Alert.AlertType.ERROR, "Erreur", "Impossible d'ouvrir les détails.");
        }
    }

    private void showAlert(Alert.AlertType type, String title, String content) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
