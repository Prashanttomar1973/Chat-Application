package com.chat.client;

import com.chat.model.Message;
import com.google.gson.Gson;
import javafx.application.Platform;

import java.io.*;
import java.net.Socket;
import java.util.function.Consumer;

public class ChatClient {
    private static final String HOST = "localhost";
    private static final int PORT = 12345;
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private Gson gson = new Gson();
    private Consumer<Message> onMessageReceived;

    private static ChatClient instance;

    private ChatClient() {
        try {
            socket = new Socket(HOST, PORT);
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            startListening();
        } catch (IOException e) {
            System.err.println("Could not connect to server at " + HOST + ":" + PORT);
        }
    }

    public static synchronized ChatClient getInstance() {
        if (instance == null) {
            instance = new ChatClient();
        }
        return instance;
    }

    public boolean isConnected() {
        return socket != null && !socket.isClosed();
    }

    private void startListening() {
        new Thread(() -> {
            try {
                String input;
                if (in == null) return;
                while ((input = in.readLine()) != null) {
                    Message msg = gson.fromJson(input, Message.class);
                    if (onMessageReceived != null) {
                        Platform.runLater(() -> onMessageReceived.accept(msg));
                    }
                }
            } catch (IOException e) {
                System.err.println("Disconnected from server.");
            }
        }).start();
    }

    public void sendMessage(Message msg) {
        if (out != null) {
            out.println(gson.toJson(msg));
        } else {
            System.err.println("Cannot send message: Not connected to server.");
        }
    }

    public void setOnMessageReceived(Consumer<Message> callback) {
        this.onMessageReceived = callback;
    }
}
