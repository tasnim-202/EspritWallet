package com.espritwallet.controller;

import com.espritwallet.dao.CreditDAO;
import com.espritwallet.model.Credit;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.HBox;

import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.LocalDateTime;

public class AdminCreditDashboardController {

    @FXML private Label totalCreditsLabel;
    @FXML private Label approvedCountLabel;
    @FXML private Label pendingCountLabel;
    @FXML private Label totalAmountLabel;

    @FXML private TextField searchField;
    @FXML private TableView<Credit> creditsTable;
    @FXML private TableColumn<Credit, Integer> idCol;
    @FXML private TableColumn<Credit, String> userCol;
    @FXML private TableColumn<Credit, String> amountCol;
    @FXML private TableColumn<Credit, String> rateCol;
    @FXML private TableColumn<Credit, Integer> durationCol;
    @FXML private TableColumn<Credit, String> monthlyCol;
    @FXML private TableColumn<Credit, String> statusCol;
    @FXML private TableColumn<Credit, Void> actionsCol;

    private final CreditDAO creditDao = new CreditDAO();
    private final ObservableList<Credit> masterList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        setupTable();
        refreshData();
        setupSearch();
    }

    private void setupTable() {
        idCol.setCellValueFactory(new PropertyValueFactory<>("id"));
        userCol.setCellValueFactory(new PropertyValueFactory<>("userName"));
        amountCol.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f TND", c.getValue().getAmount())));
        rateCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getInterestRate() + "%"));
        durationCol.setCellValueFactory(new PropertyValueFactory<>("durationMonths"));
        monthlyCol.setCellValueFactory(c -> new SimpleStringProperty(String.format("%.2f TND", c.getValue().getMonthlyPayment())));
        statusCol.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStatus().name()));

        actionsCol.setCellFactory(param -> new TableCell<>() {
            private final Button approveBtn = new Button("✔");
            private final Button rejectBtn = new Button("✖");
            private final Button deleteBtn = new Button("🗑");
            private final HBox container = new HBox(5, approveBtn, rejectBtn, deleteBtn);

            {
                approveBtn.setStyle("-fx-background-color: #16a34a; -fx-text-fill: white;");
                rejectBtn.setStyle("-fx-background-color: #ea580c; -fx-text-fill: white;");
                deleteBtn.setStyle("-fx-background-color: #ef4444; -fx-text-fill: white;");

                approveBtn.setOnAction(e -> handleStatusChange(getTableView().getItems().get(getIndex()), Credit.Status.APPROVED));
                rejectBtn.setOnAction(e -> handleStatusChange(getTableView().getItems().get(getIndex()), Credit.Status.REJECTED));
                deleteBtn.setOnAction(e -> handleDelete(getTableView().getItems().get(getIndex())));
            }

            @Override
            protected void updateItem(Void item, boolean empty) {
                super.updateItem(item, empty);
                if (empty) {
                    setGraphic(null);
                } else {
                    Credit c = getTableView().getItems().get(getIndex());
                    approveBtn.setVisible(c.getStatus() == Credit.Status.PENDING);
                    rejectBtn.setVisible(c.getStatus() == Credit.Status.PENDING);
                    deleteBtn.setVisible(c.getStatus() == Credit.Status.PENDING);
                    setGraphic(container);
                }
            }
        });
    }

    private void refreshData() {
        try {
            masterList.setAll(creditDao.findAll());
            updateKpis();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void updateKpis() {
        int approved = 0;
        int pending = 0;
        BigDecimal totalVolume = BigDecimal.ZERO;

        for (Credit c : masterList) {
            if (c.getStatus() == Credit.Status.APPROVED) {
                approved++;
                totalVolume = totalVolume.add(c.getAmount());
            } else if (c.getStatus() == Credit.Status.PENDING) {
                pending++;
            }
        }

        totalCreditsLabel.setText(String.valueOf(masterList.size()));
        approvedCountLabel.setText(String.valueOf(approved));
        pendingCountLabel.setText(String.valueOf(pending));
        totalAmountLabel.setText(String.format("%.2f TND", totalVolume));
    }

    private void setupSearch() {
        FilteredList<Credit> filteredData = new FilteredList<>(masterList, p -> true);
        searchField.textProperty().addListener((observable, oldValue, newValue) -> {
            filteredData.setPredicate(credit -> {
                if (newValue == null || newValue.isEmpty()) return true;
                return credit.getUserName().toLowerCase().contains(newValue.toLowerCase());
            });
        });
        creditsTable.setItems(filteredData);
    }

    private void handleStatusChange(Credit c, Credit.Status newStatus) {
        try {
            c.setStatus(newStatus);
            if (newStatus == Credit.Status.APPROVED) {
                c.setApprovalDate(LocalDateTime.now());
            }
            creditDao.update(c);
            refreshData();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void handleDelete(Credit c) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Supprimer définitivement cette demande ?", ButtonType.YES, ButtonType.NO);
        alert.showAndWait().ifPresent(res -> {
            if (res == ButtonType.YES) {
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
