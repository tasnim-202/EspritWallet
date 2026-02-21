package com.espritwallet.controller;

import com.espritwallet.dao.CreditDAO;
import com.espritwallet.model.Credit;
import com.espritwallet.model.User;
import com.espritwallet.utils.SessionManager;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;

public class UserCreditDashboardController {

    @FXML private Label totalBalanceLabel;
    @FXML private Label nextPaymentLabel;
    @FXML private Label pendingCountLabel;

    @FXML private TableView<Credit> creditsTable;
    @FXML private TableColumn<Credit, Integer> idCol;
    @FXML private TableColumn<Credit, String> amountCol;
    @FXML private TableColumn<Credit, String> monthlyCol;
    @FXML private TableColumn<Credit, Integer> durationCol;
    @FXML private TableColumn<Credit, String> statusCol;
    @FXML private TableColumn<Credit, String> dateCol;
    @FXML private TableColumn<Credit, Void> actionsCol;

    private final CreditDAO creditDao = new CreditDAO();
    private final ObservableList<Credit> creditList = FXCollections.observableArrayList();
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    @FXML
    public void initialize() {
        setupTable();
        refreshData();
    }

    private void setupTable() {
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        amountCol.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f TND", c.getValue().getAmount())));
        monthlyCol.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f TND", c.getValue().getMonthlyPayment())));
        durationCol.setCellValueFactory(new PropertyValueFactory<>("durationMonths"));
        statusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().name()));
        dateCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRequestDate().format(formatter)));

        actionsCol.setCellFactory(param -> new TableCell<>() {
            private final Button cancelBtn = new Button("Annuler");
            {
                cancelBtn.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white; -fx-font-size: 11;");
                cancelBtn.setOnAction(event -> {
                    Credit c = getTableView().getItems().get(getIndex());
                    handleCancelRequest(c);
                });
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Credit c = getTableView().getItems().get(getIndex());
                    if (c.getStatus() == Credit.Status.PENDING) {
                        setGraphic(cancelBtn);
                    } else {
                        setGraphic(null);
                    }
                }
            }
        });
    }

    private void refreshData() {
        User user = SessionManager.getCurrentUser();
        if (user == null) return;

        try {
            creditList.setAll(creditDao.findByUser(user.getId()));
            creditsTable.setItems(creditList);

            BigDecimal totalBalance = BigDecimal.ZERO;
            BigDecimal maxMonthly = BigDecimal.ZERO;
            int pending = 0;

            for (Credit c : creditList) {
                if (c.getStatus() == Credit.Status.APPROVED) {
                    totalBalance = totalBalance.add(c.getTotalAmount());
                    maxMonthly = maxMonthly.add(c.getMonthlyPayment());
                } else if (c.getStatus() == Credit.Status.PENDING) {
                    pending++;
                }
            }

            totalBalanceLabel.setText(String.format("%.2f TND", totalBalance));
            nextPaymentLabel.setText(String.format("%.2f TND", maxMonthly));
            pendingCountLabel.setText(String.valueOf(pending));

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleNewRequest() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/espritwallet/view/ApplyCreditForm.fxml"));
            Parent root = loader.load();
            ApplyCreditFormController controller = loader.getController();
            controller.setOnSave(this::refreshData);

            Stage stage = new Stage();
            stage.setTitle("Nouvelle Demande");
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setScene(new Scene(root));
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void handleCancelRequest(Credit c) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Voulez-vous vraiment annuler cette demande ?", ButtonType.YES, ButtonType.NO);
        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                try {
                    creditDao.delete(c.getId());
                    refreshData();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        });
    }
}
