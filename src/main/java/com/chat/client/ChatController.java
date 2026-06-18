package com.chat.client;

import com.chat.model.Message;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.text.Text;

public class ChatController {
    @FXML private VBox messageContainer;
    @FXML private TextField messageField;
    @FXML private ScrollPane scrollPane;
    @FXML private Text chatWithText;
    @FXML private ListView<String> userList;

    private String currentUsername;
    private String chatTarget = null; // null = global chat

    public void setUserInfo(String username) {
        this.currentUsername = username;
        System.out.println("[CLIENT] Chat window ready for: " + username);

        // Register message handler
        ChatClient.getInstance().setOnMessageReceived(this::handleIncomingMessage);

        // Auto-scroll
        messageContainer.heightProperty().addListener((obs, old, newVal) ->
            scrollPane.setVvalue(1.0)
        );

        // Handle user selection in sidebar — open private chat
        userList.setOnMouseClicked(event -> {
            String selected = userList.getSelectionModel().getSelectedItem();
            if (selected != null && !selected.equals(currentUsername)) {
                openPrivateChat(selected);
            }
        });

        // Signal server we are ready
        ChatClient.getInstance().sendMessage(new Message(Message.Type.SUCCESS, username, "READY"));
    }

    private void openPrivateChat(String targetUser) {
        chatTarget = targetUser;
        chatWithText.setText("Chat with: " + targetUser);
        messageContainer.getChildren().clear();
        // Request history for this conversation
        Message req = new Message(Message.Type.GET_HISTORY, currentUsername, targetUser);
        ChatClient.getInstance().sendMessage(req);
        System.out.println("[CLIENT] Opened private chat with: " + targetUser);
    }

    private void handleIncomingMessage(Message msg) {
        System.out.println("[CLIENT] Received: type=" + msg.getType()
            + " sender=" + msg.getSender()
            + " receiver=" + msg.getReceiver()
            + " content=" + msg.getContent());

        Platform.runLater(() -> {
            switch (msg.getType()) {
                case HISTORY:
                    // Always show history messages (already filtered by server)
                    addMessageToUI(msg.getSender(), msg.getContent());
                    break;

                case CHAT:
                    // Only show if it belongs to the current chat context
                    String sender = msg.getSender();
                    String receiver = msg.getReceiver();
                    boolean isPrivate = receiver != null && !receiver.isEmpty();

                    if (!isPrivate) {
                        // Group message — show only if in global chat
                        if (chatTarget == null) {
                            addMessageToUI(sender, msg.getContent());
                        }
                    } else {
                        // Private message — show if in the right conversation
                        boolean isMine = sender.equals(currentUsername) && receiver.equals(chatTarget);
                        boolean isForMe = receiver.equals(currentUsername) && sender.equals(chatTarget);
                        if (isMine || isForMe) {
                            addMessageToUI(sender, msg.getContent());
                        }
                    }
                    break;

                case USERS:
                    updateUserList(msg.getContent());
                    break;

                case SUCCESS:
                    if ("CLEAR_CHAT".equals(msg.getContent())) {
                        messageContainer.getChildren().clear();
                    }
                    break;

                default:
                    break;
            }
        });
    }

    private void updateUserList(String json) {
        try {
            java.util.List<String> users = new com.google.gson.Gson().fromJson(json,
                new com.google.gson.reflect.TypeToken<java.util.List<String>>(){}.getType());
            userList.getItems().setAll(users);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @FXML
    private void handleSend() {
        String content = messageField.getText().trim();
        if (content.isEmpty() || currentUsername == null) return;

        Message msg = new Message(Message.Type.CHAT, currentUsername, content);
        if (chatTarget != null) {
            msg.setReceiver(chatTarget); // Private message
        }
        // isGroup = true only for global chat
        msg.setGroup(chatTarget == null);

        System.out.println("[CLIENT] Sending to " + (chatTarget != null ? chatTarget : "Global") + ": " + content);
        ChatClient.getInstance().sendMessage(msg);
        messageField.clear();
    }

    @FXML
    private void handleGlobalChat() {
        chatTarget = null;
        chatWithText.setText("🌐 Global Chat");
        messageContainer.getChildren().clear();
        // Request global history from server
        ChatClient.getInstance().sendMessage(new Message(Message.Type.SUCCESS, currentUsername, "READY"));
        System.out.println("[CLIENT] Switched to Global Chat");
    }

    @FXML
    private void handleLogout() {
        System.out.println("[CLIENT] Logging out...");
        ChatClient.getInstance().sendMessage(new Message(Message.Type.LOGOUT, currentUsername, "LOGOUT"));
        ChatClient.getInstance().setOnMessageReceived(null); // Clear handler
        try {
            App.showLogin();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void addMessageToUI(String sender, String content) {
        System.out.println("[CLIENT] Adding to UI: [" + sender + "]: " + content);
        boolean isMe = sender.equals(currentUsername);

        Label textLabel = new Label(content);
        textLabel.setWrapText(true);
        textLabel.setMaxWidth(350);
        textLabel.setStyle("-fx-text-fill: #cdd6f4; -fx-font-size: 14px;");

        Label senderLabel = new Label(sender);
        senderLabel.setStyle("-fx-text-fill: #89b4fa; -fx-font-weight: bold; -fx-font-size: 11px;");

        VBox bubble = new VBox(3, senderLabel, textLabel);
        bubble.setStyle(
            "-fx-background-color: " + (isMe ? "#45475a" : "#313244") + ";" +
            "-fx-background-radius: 12;" +
            "-fx-padding: 10;"
        );

        HBox row = new HBox(bubble);
        row.setPadding(new javafx.geometry.Insets(4, 10, 4, 10));
        row.setAlignment(isMe ? javafx.geometry.Pos.CENTER_RIGHT : javafx.geometry.Pos.CENTER_LEFT);

        messageContainer.getChildren().add(row);
    }
}
