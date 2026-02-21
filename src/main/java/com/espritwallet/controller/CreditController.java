package com.espritwallet.controller;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import com.espritwallet.model.CreditCardRow;
import com.espritwallet.dao.CreditDashboardDAO;
import com.espritwallet.dao.CreditDeleteDAO;

import java.text.DecimalFormat;
import java.util.List;

public class CreditController {

    @FXML private Label kpiUsers;
    @FXML private Label kpiDossiers;
    @FXML private Label kpiCredits;

    @FXML private VBox cardsContainer;
    @FXML private Label errorLabel;

    private final CreditDashboardDAO dao = new CreditDashboardDAO();
    private final CreditDeleteDAO deleteDao = new CreditDeleteDAO();

    private static final DecimalFormat MONEY = new DecimalFormat("0.00");

    @FXML
    private void initialize() {
        load();
    }

    private void load() {
        if(errorLabel != null) errorLabel.setVisible(false);
        if(cardsContainer != null) cardsContainer.getChildren().clear();

        try {
            // KPI updates (global count or user-specific? Keeping global for now or updated to user specific if methods exist)
            // Ideally we should filter KPIs by user too, but let's stick to listing credits by user first.
            if(kpiUsers != null) kpiUsers.setText(String.valueOf(dao.countUtilisateurs()));
            if(kpiDossiers != null) kpiDossiers.setText(String.valueOf(dao.countDossiers()));
            if(kpiCredits != null) kpiCredits.setText(String.valueOf(dao.countCredits()));

            int userId = com.espritwallet.utils.SessionManager.getCurrentUser().getId();
            List<CreditCardRow> rows = dao.listCreditsByUser(userId, 50);
            
            if (rows.isEmpty()) {
                Label empty = new Label("Aucun crédit trouvé.");
                empty.getStyleClass().add("muted-label");
                if(cardsContainer != null) cardsContainer.getChildren().add(empty);
                return;
            }

            for (CreditCardRow r : rows) {
                if(cardsContainer != null) cardsContainer.getChildren().add(card(r));
            }
        } catch (Exception ex) {
            if(errorLabel != null) {
                errorLabel.setText("Erreur DB: " + ex.getMessage());
                errorLabel.setVisible(true);
            }
            ex.printStackTrace();
        }
    }

    // ... (card method stays same) ...

    @FXML
    private void onRequestNewCredit() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/espritwallet/view/CreditRequestView.fxml"));
            Scene scene = new Scene(loader.load());

            CreditRequestController controller = loader.getController();
            controller.setOnSave(this::load);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Nouvelle Demande de Crédit");
            stage.setScene(scene);
            stage.showAndWait();
        } catch (Exception ex) {
             if(errorLabel != null) {
                 errorLabel.setText("Erreur ouverture demande: " + ex.getMessage());
                 errorLabel.setVisible(true);
             }
             ex.printStackTrace();
        }
    }

    private VBox card(CreditCardRow r) {
        VBox root = new VBox(8);
        root.getStyleClass().add("card"); 
        
        HBox header = new HBox(10);
        header.getStyleClass().add("card-header");

        Label badge = new Label("💳");
        
        VBox titleBox = new VBox(2);
        Label title = new Label("Crédit #" + r.idCredit() + " • " + r.nom() + " " + r.prenom());
        title.getStyleClass().add("card-title");
        Label subtitle = new Label(r.email());
        subtitle.getStyleClass().add("muted-label");
        titleBox.getChildren().addAll(title, subtitle);

        Label tag = new Label(r.dossierStatut());
        tag.getStyleClass().add("tag");
        tag.getStyleClass().add(statusClass(r.dossierStatut()));

        Button editBtn = new Button("Modifier");
        editBtn.getStyleClass().add("small-button");
        editBtn.setOnAction(e -> openEditDialog(r));

        Button deleteBtn = new Button("Supprimer");
        deleteBtn.getStyleClass().add("small-danger-button");
        deleteBtn.setOnAction(e -> onDelete(r));

        header.getChildren().addAll(badge, titleBox);
        
        javafx.scene.layout.Region spacer = new javafx.scene.layout.Region();
        HBox.setHgrow(spacer, javafx.scene.layout.Priority.ALWAYS);
        
        header.getChildren().addAll(spacer, editBtn, deleteBtn, tag);

        VBox body = new VBox(6);
        body.setPadding(new javafx.geometry.Insets(10));
        
        String penaliteStr = r.penalite() == null ? "0.00" : MONEY.format(r.penalite());
        String totalStr = r.totalAPayer() == null ? "—" : MONEY.format(r.totalAPayer());

        body.getChildren().addAll(
                line("Num dossier", r.numDossier() == null ? "—" : String.valueOf(r.numDossier())),
                line("Date demande", String.valueOf(r.dateDemande())),
                line("Montant", MONEY.format(r.montant())),
                line("Taux", r.tauxInteret() + "%"),
                line("Durée", r.duree() + " mois"),
                line("Revenu", MONEY.format(r.revenu())),
                line("Pénalité", penaliteStr),
                line("Total à payer", totalStr)
        );

        root.getChildren().addAll(header, body);
        return root;
    }

    private void openEditDialog(CreditCardRow row) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/espritwallet/view/EditCreditView.fxml"));
            Scene scene = new Scene(loader.load());

            EditCreditController controller = loader.getController();
            controller.init(row, this::load);

            Stage stage = new Stage();
            stage.initModality(Modality.APPLICATION_MODAL);
            stage.setTitle("Modifier crédit");
            stage.setScene(scene);
            stage.showAndWait();
        } catch (Exception ex) {
            if(errorLabel != null) {
                errorLabel.setText("Erreur ouverture modification: " + ex.getMessage());
                errorLabel.setVisible(true);
            }
            ex.printStackTrace();
        }
    }

    private void onDelete(CreditCardRow row) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmation");
        alert.setHeaderText("Supprimer ce crédit ?");
        alert.setContentText("Cette action supprimera le crédit.\n" +
                "Si le dossier n'a plus de crédits, il sera supprimé.\n" +
                "Si l'utilisateur n'a plus de dossiers, il sera supprimé.");

        alert.showAndWait().ifPresent(response -> {
             if (response == ButtonType.OK) {
                try {
                    deleteDao.deleteByCreditId(row.idCredit());
                    load();
                } catch (Exception ex) {
                    if(errorLabel != null) {
                        errorLabel.setText("Erreur suppression: " + ex.getMessage());
                        errorLabel.setVisible(true);
                    }
                    ex.printStackTrace();
                }
             }
        });
    }

    private HBox line(String k, String v) {
        HBox row = new HBox(10);
        Label key = new Label(k + ":");
        key.setStyle("-fx-font-weight: bold; -fx-text-fill: #666;");
        Label val = new Label(v == null || v.isBlank() ? "—" : v);
        row.getChildren().addAll(key, val);
        return row;
    }

    private String statusClass(String statut) {
        if (statut == null) return "tag-warning";
        String s = statut.toLowerCase();
        if (s.contains("appr")) return "tag-success";
        if (s.contains("rej")) return "tag-danger";
        return "tag-warning";
    }


}
