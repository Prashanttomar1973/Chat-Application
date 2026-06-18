package com.chat.server;

import com.chat.db.DatabaseManager;
import com.chat.model.Message;
import com.google.gson.Gson;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChatServer {
    private static final int PORT = 12345;
    private static List<ClientHandler> clients = new CopyOnWriteArrayList<>();
    private static Gson gson = new Gson();

    public static void main(String[] args) {
        System.out.println("Chat Server started on port " + PORT);
        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket socket = serverSocket.accept();
                System.out.println("New client connected: " + socket.getInetAddress());
                ClientHandler clientHandler = new ClientHandler(socket);
                clients.add(clientHandler);
                new Thread(clientHandler).start();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void broadcast(Message message, ClientHandler sender) {
        String json = gson.toJson(message);
        for (ClientHandler client : clients) {
            client.sendMessage(json);
        }
    }

    public static void broadcastUserList() {
        List<String> userList = new ArrayList<>();
        for (ClientHandler client : clients) {
            if (client.getUsername() != null) {
                userList.add(client.getUsername());
            }
        }
        Message msg = new Message(Message.Type.USERS, "Server", gson.toJson(userList));
        broadcast(msg, null);
    }

    public static ClientHandler getClientByUsername(String username) {
        for (ClientHandler client : clients) {
            if (username.equals(client.getUsername())) return client;
        }
        return null;
    }

    public static void removeClient(ClientHandler client) {
        clients.remove(client);
        broadcastUserList();
    }
}
