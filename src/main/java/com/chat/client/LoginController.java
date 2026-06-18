package com.chat.client;

import com.chat.model.Message;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.*;

public class LoginController {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label statusLabel;

    public void initialize() {
        if (!ChatClient.getInstance().isConnected()) {
            statusLabel.setText("Warning: Server offline.");
        }

        ChatClient.getInstance().setOnMessageReceived(msg -> {
            // All UI updates MUST be on JavaFX thread
            Platform.runLater(() -> {
                if (msg.getType() == Message.Type.SUCCESS) {
                    String content = msg.getContent();
                    if ("Login Successful".equals(content)) {
                        try {
                            App.showChat(usernameField.getText());
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    } else if ("Registration Successful".equals(content)) {
                        statusLabel.setText("Registered! You can now log in.");
                    }
                } else if (msg.getType() == Message.Type.ERROR) {
                    statusLabel.setText(msg.getContent());
                }
            });
        });
    }

    @FXML
    private void handleLogin() {
        if (!ChatClient.getInstance().isConnected()) {
            statusLabel.setText("Error: Not connected to server.");
            return;
        }
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();
        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Please fill all fields");
            return;
        }
        statusLabel.setText("Logging in...");
        ChatClient.getInstance().sendMessage(new Message(Message.Type.LOGIN, username, password));
    }

    @FXML
    private void handleRegister() {
        if (!ChatClient.getInstance().isConnected()) {
            statusLabel.setText("Error: Not connected to server.");
            return;
        }
        String username = usernameField.getText().trim();
        String password = passwordField.getText().trim();
        if (username.isEmpty() || password.isEmpty()) {
            statusLabel.setText("Please fill all fields");
            return;
        }
        statusLabel.setText("Registering...");
        ChatClient.getInstance().sendMessage(new Message(Message.Type.REGISTER, username, password));
    }
}
