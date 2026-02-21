package com.espritwallet.controller;

import com.espritwallet.model.Card;
import com.espritwallet.model.User;
import com.espritwallet.service.CardService;
import com.espritwallet.utils.SessionManager;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class CardController {

    private final CardService cardService = new CardService();

    @FXML private HBox cardsContainer;
    
    // KPI Labels
    @FXML private Label totalCardsLabel;
    @FXML private Label totalBalanceLabel;
    @FXML private Label totalTransactionsLabel;

    // Selection Panel
    @FXML private VBox selectedCardActions; 
    @FXML private Label cardStatusLabel;
    @FXML private Label cardLimitLabel;
    @FXML private Button btnBlock;
    @FXML private Button btnUnblock;
    @FXML private Button btnDelete;

    @FXML private ListView<String> transactionsList;
    
    // State
    private Card currentCard; 
    private List<Card> userCards;
    private final ObservableList<String> transactionsListItems = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        if (transactionsList != null) transactionsList.setItems(transactionsListItems);

        User user = SessionManager.getCurrentUser();
        if (user != null) {
            loadUserCards(Long.valueOf(user.getId()));
        } else {
            System.err.println("No user logged in (CardController)");
        }
    }

    private void loadUserCards(Long userId) {
        userCards = cardService.getUserCards(userId);
        if (cardsContainer != null) cardsContainer.getChildren().clear();
        
        // Calculate KPIs
        int totalCards = userCards.size();
        BigDecimal totalBalance = userCards.stream()
                .map(Card::getBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        
        int totalTrans = 0;
        for (Card c : userCards) {
            totalTrans += cardService.loadHistoryForCard(c).size();
        }

        if (totalCardsLabel != null) totalCardsLabel.setText(String.valueOf(totalCards));
        if (totalBalanceLabel != null) totalBalanceLabel.setText(String.format("%.2f", totalBalance));
        if (totalTransactionsLabel != null) totalTransactionsLabel.setText(String.valueOf(totalTrans));

        if (userCards.isEmpty()) {
            if (cardsContainer != null) {
                Label noCardLabel = new Label("Aucune carte active.");
                noCardLabel.setStyle("-fx-text-fill: #7A8BA0; -fx-font-size: 14px;");
                cardsContainer.getChildren().add(noCardLabel);
            }
            currentCard = null;
            updateSelectionPanel();
        } else {
            for (Card card : userCards) {
                if (cardsContainer != null) 
                    cardsContainer.getChildren().add(createCardNode(card));
            }
            
            // Re-select current or select first
            if (currentCard == null || userCards.stream().noneMatch(c -> c.getId().equals(currentCard.getId()))) {
                selectCard(userCards.get(0));
            } else {
                userCards.stream().filter(c -> c.getId().equals(currentCard.getId()))
                        .findFirst().ifPresent(this::selectCard);
            }
        }
    }

    private void selectCard(Card card) {
        this.currentCard = card;
        
        // Visual Selection
        if (cardsContainer != null) {
            for (javafx.scene.Node node : cardsContainer.getChildren()) {
                if (node instanceof StackPane) {
                    StackPane pane = (StackPane) node;
                    Card nodeCard = (Card) pane.getUserData();
                    if (nodeCard != null && nodeCard.getId().equals(card.getId())) {
                        pane.getStyleClass().removeAll("card-selected");
                        pane.getStyleClass().add("card-selected");
                    } else {
                        pane.getStyleClass().remove("card-selected");
                    }
                }
            }
        }
        
        // History
        List<String> history = cardService.loadHistoryForCard(card);
        transactionsListItems.setAll(history);
        
        updateSelectionPanel();
    }

    private void updateSelectionPanel() {
        boolean hasCard = (currentCard != null);
        if (selectedCardActions != null) {
            selectedCardActions.setVisible(hasCard);
            selectedCardActions.setManaged(hasCard);
        }
        
        if (!hasCard) return;

        // Populate Details
        if (cardStatusLabel != null) {
            String status = currentCard.getStatus();
            cardStatusLabel.setText(status.toUpperCase());
            cardStatusLabel.getStyleClass().removeAll("status-badge-pending", "status-badge-success", "status-badge-blocked");
            if ("BLOCKED".equalsIgnoreCase(status)) cardStatusLabel.getStyleClass().add("status-badge-blocked");
            else if ("ACTIVE".equalsIgnoreCase(status)) cardStatusLabel.getStyleClass().add("status-badge-success");
            else cardStatusLabel.getStyleClass().add("status-badge-pending");
        }
        
        if (cardLimitLabel != null) {
            cardLimitLabel.setText("Limite de dépenses: " + currentCard.getLimitAmount() + " TND");
        }

        boolean isBlocked = "BLOCKED".equalsIgnoreCase(currentCard.getStatus());
        if (btnBlock != null) { btnBlock.setVisible(!isBlocked); btnBlock.setManaged(!isBlocked); }
        if (btnUnblock != null) { btnUnblock.setVisible(isBlocked); btnUnblock.setManaged(isBlocked); }
    }

    private javafx.scene.Node createCardNode(Card card) {
        StackPane cardPane = new StackPane();
        cardPane.setUserData(card);
        cardPane.getStyleClass().add("real-card-premium");
        
        // Pattern Overlay for texture
        Region patternOverlay = new Region();
        patternOverlay.getStyleClass().add("card-pattern-overlay");
        patternOverlay.setMouseTransparent(true);
        
        if ("BLOCKED".equalsIgnoreCase(card.getStatus())) {
            cardPane.getStyleClass().add("card-blocked");
        }

        VBox contentBox = new VBox();
        contentBox.setPadding(new Insets(22));
        contentBox.setSpacing(10);
        
        // Header Row: Bank Name | Logo
        HBox topRow = new HBox();
        topRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        Label bankName = new Label("ESPRIT WALLET");
        bankName.getStyleClass().add("card-bank-name");
        
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        
        Label brandLogo = new Label(card.getCardType().toUpperCase().contains("VISA") ? "VISA" : "MasterCard");
        brandLogo.getStyleClass().add("card-logo-visa-premium");
        topRow.getChildren().addAll(bankName, spacer, brandLogo);

        // Chip and Contactless Icon
        HBox middleRow = new HBox(15);
        middleRow.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        middleRow.setPadding(new Insets(5, 0, 5, 0));
        
        Region chip = new Region();
        chip.getStyleClass().add("card-chip-premium");
        
        // Small contactless mock icon using labels
        Label contactlessIcon = new Label("))"); 
        contactlessIcon.setStyle("-fx-text-fill: rgba(255,255,255,0.7); -fx-font-size: 18px; -fx-rotate: 90; -fx-font-weight: bold;");
        
        middleRow.getChildren().addAll(chip, contactlessIcon);
        
        // Card Number
        Label numberLabel = new Label(formatCardNumber(card.getCardNumber()));
        numberLabel.getStyleClass().add("card-number-premium");
        VBox.setMargin(numberLabel, new Insets(5, 0, 10, 0));

        // Bottom Details
        HBox bottomRow = new HBox(30);
        bottomRow.setAlignment(javafx.geometry.Pos.BOTTOM_LEFT);
        
        VBox holderBox = new VBox(2);
        Label holderValue = new Label(card.getLabel() != null ? card.getLabel().toUpperCase() : "PREMIUM USER");
        holderValue.getStyleClass().add("card-holder-premium");
        holderBox.getChildren().addAll(
            new Label("CARD HOLDER") {{ getStyleClass().add("card-label-small"); }},
            holderValue
        );

        VBox expiryBox = new VBox(2);
        Label expValue = new Label(card.getExpiryDisplay());
        expValue.getStyleClass().add("card-holder-premium");
        expiryBox.getChildren().addAll(
            new Label("GOOD THRU") {{ getStyleClass().add("card-label-small"); }},
            expValue
        );

        Region bottomSpacer = new Region();
        HBox.setHgrow(bottomSpacer, Priority.ALWAYS);
        
        Label balanceLabel = new Label(card.getBalance() + " TND");
        balanceLabel.setStyle("-fx-text-fill: white; -fx-font-weight: 800; -fx-font-size: 15px;");
        VBox balanceBox = new VBox(2);
        balanceBox.setAlignment(javafx.geometry.Pos.BOTTOM_RIGHT);
        balanceBox.getChildren().addAll(new Label("BALANCE"){{getStyleClass().add("card-label-small");}}, balanceLabel);

        bottomRow.getChildren().addAll(holderBox, expiryBox, bottomSpacer, balanceBox);
        
        contentBox.getChildren().addAll(topRow, middleRow, numberLabel, bottomRow);
        cardPane.getChildren().addAll(patternOverlay, contentBox);

        if ("BLOCKED".equalsIgnoreCase(card.getStatus())) {
            StackPane overlay = new StackPane();
            overlay.setStyle("-fx-background-color: rgba(0,0,0,0.7); -fx-background-radius: 20;");
            Label blockLbl = new Label("DISABLED");
            blockLbl.setStyle("-fx-text-fill: #FF4D4D; -fx-font-weight: 900; -fx-font-size: 24px; -fx-border-color: #FF4D4D; -fx-border-width: 3; -fx-padding: 10 20; -fx-rotate: -15; -fx-background-color: rgba(0,0,0,0.3);");
            overlay.getChildren().add(blockLbl);
            cardPane.getChildren().add(overlay);
        }

        cardPane.setOnMouseClicked(e -> selectCard(card));
        return cardPane;
    }

    private String formatCardNumber(String number) {
        if (number == null) return "**** **** **** ****";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < number.length(); i++) {
            if (i > 0 && i % 4 == 0) sb.append(" ");
            sb.append(number.charAt(i));
        }
        return sb.toString();
    }

    // ── POPUP ACTIONS ──────────────────────────────────────────

    @FXML
    private void handleNewCardRequest() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/espritwallet/view/CardFormPopup.fxml"));
            VBox root = loader.load();
            CardFormController controller = loader.getController();

            controller.setOnSave(card -> refresh());

            showPopup(root, "Nouvelle Carte");
        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Erreur chargement popup: " + e.getMessage()).show();
        }
    }

    @FXML
    private void handleNewTransfer() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/espritwallet/view/TransferPopup.fxml"));
            VBox root = loader.load();
            TransferController controller = loader.getController();

            controller.setCards(userCards, currentCard);
            controller.setOnSuccess(this::refresh);

            showPopup(root, "Virement Bancaire");
        } catch (Exception e) {
            e.printStackTrace();
            new Alert(Alert.AlertType.ERROR, "Erreur chargement popup: " + e.getMessage()).show();
        }
    }

    private void showPopup(VBox root, String title) {
        Scene scene = new Scene(root);
        scene.getStylesheets().add(getClass().getResource("/com/espritwallet/css/style.css").toExternalForm());
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        stage.setTitle(title);
        stage.setScene(scene);
        stage.setResizable(false);
        stage.showAndWait();
    }

    // ── STATUS ACTIONS ──────────────────────────────────────────

    @FXML
    private void onBlockCard() {
        if (currentCard == null) return;
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Bloquer cette carte ?", ButtonType.YES, ButtonType.NO);
        alert.showAndWait().ifPresent(resp -> {
            if (resp == ButtonType.YES) {
                cardService.updateCardStatus(currentCard, "BLOCKED");
                refresh();
            }
        });
    }

    @FXML
    private void onUnblockCard() {
        if (currentCard == null) return;
        cardService.unblockCard(currentCard);
        refresh();
    }

    @FXML
    private void onDeleteCard() {
        if (currentCard == null) return;
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Supprimer définitivement cette carte ?", ButtonType.YES, ButtonType.NO);
        alert.showAndWait().ifPresent(resp -> {
            if (resp == ButtonType.YES) {
                cardService.removeCard(currentCard);
                currentCard = null;
                refresh();
            }
        });
    }

    private void refresh() {
        User user = SessionManager.getCurrentUser();
        if (user != null) loadUserCards(Long.valueOf(user.getId()));
    }
}
