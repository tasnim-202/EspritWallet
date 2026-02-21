package com.espritwallet.controller;

import com.espritwallet.dao.DigitalChequeDAO;
import com.espritwallet.model.DigitalCheque;
import com.espritwallet.model.DigitalCheque.Status;
import com.espritwallet.utils.DatabaseConnection;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.util.Callback;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class AdminDigitalChequeController {

    @FXML private TableView<DigitalCheque> digitalChequesTable;
    @FXML private TableColumn<DigitalCheque, String> colNumber;
    @FXML private TableColumn<DigitalCheque, String> colAmount;
    @FXML private TableColumn<DigitalCheque, String> colSender;
    @FXML private TableColumn<DigitalCheque, String> colIban;
    @FXML private TableColumn<DigitalCheque, String> colDate;
    @FXML private TableColumn<DigitalCheque, String> colStatus;
    @FXML private TableColumn<DigitalCheque, Void> colActions;

    private final DigitalChequeDAO dao = new DigitalChequeDAO();
    private final ObservableList<DigitalCheque> chequeList = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        colNumber.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getChequeNumber()));
        colAmount.setCellValueFactory(cd -> new SimpleStringProperty(String.format("%.2f", cd.getValue().getAmount())));
        colSender.setCellValueFactory(cd -> new SimpleStringProperty("ID: " + cd.getValue().getSenderId()));
        colIban.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getReceiverIban()));
        colDate.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getCreatedAt().toString()));
        colStatus.setCellValueFactory(cd -> new SimpleStringProperty(cd.getValue().getStatus().name()));

        setupActionColumn();
        handleRefresh();
    }

    private void setupActionColumn() {
        colActions.setCellFactory(new Callback<>() {
            @Override
            public TableCell<DigitalCheque, Void> call(final TableColumn<DigitalCheque, Void> param) {
                return new TableCell<>() {
                    private final Button btnApprove = new Button("✅");
                    private final Button btnReject = new Button("❌");
                    private final HBox pane = new HBox(8, btnApprove, btnReject);

                    {
                        btnApprove.setStyle("-fx-background-color: #10B981; -fx-text-fill: white; -fx-cursor: hand; -fx-background-radius: 6;");
                        btnReject.setStyle("-fx-background-color: #EF4444; -fx-text-fill: white; -fx-cursor: hand; -fx-background-radius: 6;");
                        
                        btnApprove.setOnAction(e -> {
                            DigitalCheque dc = getTableView().getItems().get(getIndex());
                            handleApprove(dc);
                        });
                        
                        btnReject.setOnAction(e -> {
                            DigitalCheque dc = getTableView().getItems().get(getIndex());
                            handleReject(dc);
                        });
                    }

                    @Override
                    protected void updateItem(Void item, boolean empty) {
                        super.updateItem(item, empty);
                        if (empty) {
                            setGraphic(null);
                        } else {
                            DigitalCheque dc = getTableView().getItems().get(getIndex());
                            if (dc.getStatus() == Status.PENDING_BANK) {
                                setGraphic(pane);
                            } else {
                                setGraphic(null);
                            }
                        }
                    }
                };
            }
        });
    }

    @FXML
    private void handleRefresh() {
        chequeList.setAll(loadPendingCheques());
        digitalChequesTable.setItems(chequeList);
    }

    private List<DigitalCheque> loadPendingCheques() {
        List<DigitalCheque> list = new ArrayList<>();
        String sql = "SELECT * FROM digital_cheques WHERE status = 'PENDING_BANK' ORDER BY created_at DESC";
        try (Connection conn = DatabaseConnection.getInstance().getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    private void handleApprove(DigitalCheque dc) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Approuver le virement de " + dc.getAmount() + " TND vers l'IBAN " + dc.getReceiverIban() + " ?", ButtonType.YES, ButtonType.NO);
        alert.showAndWait().ifPresent(response -> {
            if (response == ButtonType.YES) {
                if (performBankApprovalRedemption(dc)) {
                    handleRefresh();
                    showInfo("Succès", "Le virement a été approuvé et le compte débité.");
                } else {
                    showError("Erreur", "Fonds insuffisants ou erreur de transaction.");
                }
            }
        });
    }

    private void handleReject(DigitalCheque dc) {
        dc.setStatus(Status.ISSUED); // Mark back to issued so user can try again or cancel
        if (dao.update(dc)) {
            dao.logAttempt(dc.getId(), "ADMIN_REJECT_BANK", null, "Transfer to bank rejected by admin.");
            handleRefresh();
        }
    }

    private boolean performBankApprovalRedemption(DigitalCheque dc) {
        Connection conn = null;
        try {
            conn = DatabaseConnection.getInstance().getConnection();
            conn.setAutoCommit(false);

            // 1. Debit Sender Account
            String debitSql = "UPDATE accounts SET balance = balance - ? WHERE id_user = ? AND balance >= ?";
            try (PreparedStatement psDebit = conn.prepareStatement(debitSql)) {
                psDebit.setDouble(1, dc.getAmount());
                psDebit.setInt(2, dc.getSenderId());
                psDebit.setDouble(3, dc.getAmount());
                if (psDebit.executeUpdate() == 0) {
                    conn.rollback();
                    return false;
                }
            }

            // 2. Sync Sender User balance
            String syncSender = "UPDATE users SET balance = balance - ? WHERE id_user = ?";
            try (PreparedStatement ps = conn.prepareStatement(syncSender)) {
                ps.setDouble(1, dc.getAmount());
                ps.setInt(2, dc.getSenderId());
                ps.executeUpdate();
            }

            // 3. Mark Cheque REDEEMED
            String chequeSql = "UPDATE digital_cheques SET status = 'REDEEMED', redeemed_at = NOW() WHERE id = ?";
            try (PreparedStatement psCheque = conn.prepareStatement(chequeSql)) {
                psCheque.setInt(1, dc.getId());
                psCheque.executeUpdate();
            }

            dao.logAttempt(dc.getId(), "ADMIN_APPROVE_BANK", null, "Bank transfer approved. Sender debited.");
            conn.commit();
            return true;
        } catch (SQLException e) {
            if (conn != null) try { conn.rollback(); } catch (SQLException ex) { ex.printStackTrace(); }
            e.printStackTrace();
        }
        return false;
    }

    private void showInfo(String title, String msg) {
        new Alert(Alert.AlertType.INFORMATION, msg).show();
    }

    private void showError(String title, String msg) {
        new Alert(Alert.AlertType.ERROR, msg).show();
    }

    private DigitalCheque mapRow(ResultSet rs) throws SQLException {
        DigitalCheque dc = new DigitalCheque();
        dc.setId(rs.getInt("id"));
        dc.setChequeNumber(rs.getString("cheque_number"));
        dc.setSenderId(rs.getInt("sender_id"));
        int rid = rs.getInt("receiver_id");
        if (!rs.wasNull()) dc.setReceiverId(rid);
        dc.setReceiverIban(rs.getString("receiver_iban"));
        dc.setAmount(rs.getDouble("amount"));
        dc.setSecureToken(rs.getString("secure_token"));
        dc.setStatus(DigitalCheque.Status.valueOf(rs.getString("status")));
        dc.setExpirationDate(rs.getDate("expiration_date").toLocalDate());
        java.sql.Timestamp tc = rs.getTimestamp("created_at");
        if (tc != null) dc.setCreatedAt(tc.toLocalDateTime());
        return dc;
    }
}
