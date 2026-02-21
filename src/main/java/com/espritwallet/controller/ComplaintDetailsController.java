package com.espritwallet.controller;

import com.espritwallet.dao.ComplaintResponseDAO;
import com.espritwallet.model.Complaint;
import com.espritwallet.model.ComplaintResponse;
import com.espritwallet.model.User;
import com.espritwallet.utils.SessionManager;

import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Font;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class ComplaintDetailsController {

    @FXML private Label subjectLabel;
    @FXML private Label statusLabel;
    @FXML private Label dateLabel;
    @FXML private Label categoryLabel;
    @FXML private Label priorityLabel;
    @FXML private Label descLabel;

    @FXML private VBox chatBox;
    @FXML private TextArea replyField;
    @FXML private HBox adminControls;

    private Complaint complaint;
    private final ComplaintResponseDAO responseDAO = new ComplaintResponseDAO();
    private final com.espritwallet.dao.ComplaintDAO complaintDAO = new com.espritwallet.dao.ComplaintDAO();
    private final DateTimeFormatter dtf = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public void setComplaint(Complaint c) {
        this.complaint = c;
        if (c != null) {
            subjectLabel.setText(c.getTitle());
            statusLabel.setText(c.getStatus().name());
            dateLabel.setText(c.getCreatedAt().format(dtf));
            categoryLabel.setText("Catégorie: " + c.getCategory().name());
            priorityLabel.setText("Priorité: " + c.getPriority().name());
            descLabel.setText(c.getDescription());

            loadChat();

            User user = SessionManager.getCurrentUser();
            if (user != null && "ADMIN".equals(user.getRole())) {
                adminControls.setVisible(true);
                adminControls.setManaged(true);
            }
        }
    }

    private void loadChat() {
        chatBox.getChildren().clear();
        List<ComplaintResponse> responses = responseDAO.findByComplaint(complaint.getId());

        for (ComplaintResponse r : responses) {
            addMessageBubble(r);
        }
    }

    private void addMessageBubble(ComplaintResponse r) {
        VBox bubble = new VBox();
        bubble.setMaxWidth(400);
        bubble.setPadding(new javafx.geometry.Insets(8));
        bubble.setStyle("-fx-background-radius: 12;");

        Label sender = new Label(r.getResponderName() + " (" + r.getCreatedAt().format(dtf) + ")");
        sender.setFont(Font.font("System", 10));
        sender.setStyle("-fx-text-fill: #718096;");

        Label msg = new Label(r.getMessage());
        msg.setWrapText(true);
        msg.setStyle("-fx-text-fill: white; -fx-font-size: 13;");

        // Determine if mine or others
        User current = SessionManager.getCurrentUser();
        boolean isMe = current != null && r.getResponderId() == current.getId();

        if (isMe) {
            bubble.setStyle("-fx-background-color: #3182CE; -fx-background-radius: 12 12 0 12;");
            bubble.setAlignment(Pos.CENTER_RIGHT);
            HBox row = new HBox(bubble);
            row.setAlignment(Pos.CENTER_RIGHT);
            chatBox.getChildren().add(row);
        } else {
            bubble.setStyle("-fx-background-color: #4A5568; -fx-background-radius: 12 12 12 0;");
            bubble.setAlignment(Pos.CENTER_LEFT);
            HBox row = new HBox(bubble);
            row.setAlignment(Pos.CENTER_LEFT);
            chatBox.getChildren().add(row);
        }
        
        bubble.getChildren().addAll(sender, msg);
    }

    @FXML
    private void handleSend() {
        String text = replyField.getText().trim();
        if (text.isEmpty()) return;

        User user = SessionManager.getCurrentUser();
        if (user == null || complaint == null) return;

        ComplaintResponse response = new ComplaintResponse(complaint.getId(), user.getId(), text);
        
        if (responseDAO.create(response)) {
             replyField.clear();
             // Manually add to view to avoid reloading everything
             response.setResponderName(user.getFullName()); // Set name for display
             addMessageBubble(response);
             // Scroll to bottom
             // ScrollPane sp = (ScrollPane) chatBox.getParent();
             // sp.setVvalue(1.0); 
        }
    }

    @FXML private void handleResolve() { updateStatus(Complaint.Status.RESOLVED); }
    @FXML private void handleReject() { updateStatus(Complaint.Status.REJECTED); }
    @FXML private void handleInReview() { updateStatus(Complaint.Status.IN_REVIEW); }

    private void updateStatus(Complaint.Status status) {
        if (complaint == null) return;
        if (complaintDAO.updateStatus(complaint.getId(), status)) {
            complaint.setStatus(status);
            statusLabel.setText(status.name());
            
            // Add system message
            User user = SessionManager.getCurrentUser();
            String msg = "Le statut a été mis à jour : " + status.name();
            ComplaintResponse sysMsg = new ComplaintResponse(complaint.getId(), user.getId(), msg);
            if(responseDAO.create(sysMsg)) {
                sysMsg.setResponderName("Système");
                addMessageBubble(sysMsg);
            }
        }
    }
}
