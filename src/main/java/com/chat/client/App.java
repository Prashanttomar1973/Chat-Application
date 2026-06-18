package com.chat.client;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class App extends Application {
    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws Exception {
        primaryStage = stage;
        showLogin();
    }

    public static void showLogin() throws Exception {
        Parent root = FXMLLoader.load(App.class.getResource("/com/chat/login.fxml"));
        primaryStage.setTitle("Chat Application - Login");
        primaryStage.setScene(new Scene(root, 400, 500));
        primaryStage.show();
    }

    public static void showChat(String username) throws Exception {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/com/chat/chat.fxml"));
        Parent root = loader.load();

        // Set scene FIRST so FXML nodes are part of the scene graph
        primaryStage.setTitle("Chat Application - " + username);
        primaryStage.setScene(new Scene(root, 850, 600));
        primaryStage.show();

        // THEN initialize controller AFTER scene is shown
        ChatController controller = loader.getController();
        controller.setUserInfo(username);
    }

    public static void main(String[] args) {
        launch(args);
    }
}
