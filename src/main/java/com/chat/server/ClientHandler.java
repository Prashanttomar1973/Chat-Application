package com.chat.server;

import com.chat.db.DatabaseManager;
import com.chat.model.Message;
import com.google.gson.Gson;

import java.io.*;
import java.net.Socket;
import java.util.List;

public class ClientHandler implements Runnable {
    private Socket socket;
    private PrintWriter out;
    private BufferedReader in;
    private Integer userId;
    private String username;
    private Gson gson = new Gson();
    private DatabaseManager db = DatabaseManager.getInstance();

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    @Override
    public void run() {
        try {
            out = new PrintWriter(socket.getOutputStream(), true);
            in = new BufferedReader(new InputStreamReader(socket.getInputStream()));

            String input;
            while ((input = in.readLine()) != null) {
                Message msg = gson.fromJson(input, Message.class);
                handleMessage(msg);
            }
        } catch (IOException e) {
            System.out.println("Client disconnected: " + (username != null ? username : "unknown"));
        } finally {
            ChatServer.removeClient(this);
            try { socket.close(); } catch (IOException e) {}
        }
    }

    private void handleMessage(Message msg) {
        switch (msg.getType()) {
            case LOGIN:
                this.userId = db.authenticateUser(msg.getSender(), msg.getContent());
                if (this.userId != null) {
                    this.username = msg.getSender();
                    sendMessage(gson.toJson(new Message(Message.Type.SUCCESS, "Server", "Login Successful")));
                } else {
                    sendMessage(gson.toJson(new Message(Message.Type.ERROR, "Server", "Invalid Credentials")));
                }
                break;

            case SUCCESS:
                if ("READY".equals(msg.getContent())) {
                    // Client UI is ready — send group chat history and user list
                    sendHistory(db.getChatHistory());
                    ChatServer.broadcastUserList();
                }
                break;

            case REGISTER:
                if (db.registerUser(msg.getSender(), msg.getContent())) {
                    sendMessage(gson.toJson(new Message(Message.Type.SUCCESS, "Server", "Registration Successful")));
                } else {
                    sendMessage(gson.toJson(new Message(Message.Type.ERROR, "Server", "User already exists")));
                }
                break;

            case CHAT:
                System.out.println("[SERVER] CHAT from: " + msg.getSender() + " to: " + msg.getReceiver() + " userId=" + userId);
                if (userId == null) {
                    System.err.println("[SERVER] userId is NULL — user not authenticated, message dropped!");
                    break;
                }
                String receiver = msg.getReceiver();
                if (receiver == null || receiver.isEmpty()) {
                    // --- Group / Global chat ---
                    try { db.saveMessage(userId, null, true, msg.getContent()); }
                    catch (Exception e) { System.err.println("[SERVER] DB error: " + e.getMessage()); }
                    ChatServer.broadcast(msg, null); // send to everyone
                } else {
                    // --- Private message ---
                    Integer receiverId = db.getUserIdByUsername(receiver);
                    try { db.saveMessage(userId, receiverId, false, msg.getContent()); }
                    catch (Exception e) { System.err.println("[SERVER] DB error: " + e.getMessage()); }
                    // Send to recipient only (and echo back to sender)
                    ClientHandler recipientHandler = ChatServer.getClientByUsername(receiver);
                    if (recipientHandler != null) {
                        recipientHandler.sendMessage(gson.toJson(msg));
                    }
                    sendMessage(gson.toJson(msg)); // echo to sender
                }
                break;

            case GET_HISTORY:
                // Client requests private history with another user
                // msg.getSender() = requesting user, msg.getContent() = target username
                if (userId == null) break;
                String targetUser = msg.getContent();
                Integer targetId = db.getUserIdByUsername(targetUser);
                if (targetId != null) {
                    // Send CLEAR signal first so client clears old messages
                    Message clear = new Message(Message.Type.SUCCESS, "Server", "CLEAR_CHAT");
                    sendMessage(gson.toJson(clear));
                    // Send private history
                    sendHistory(db.getPrivateHistory(userId, targetId));
                }
                break;

            case LOGOUT:
                System.out.println("[SERVER] User logged out: " + username);
                this.userId = null;
                this.username = null;
                ChatServer.broadcastUserList();
                break;
        }
    }

    private void sendHistory(List<String> history) {
        for (String hist : history) {
            String[] parts = hist.split("\\|\\|", 2);
            String sender = parts.length == 2 ? parts[0] : "Unknown";
            String content = parts.length == 2 ? parts[1] : hist;
            sendMessage(gson.toJson(new Message(Message.Type.HISTORY, sender, content)));
        }
    }

    public String getUsername() { return username; }

    public void sendMessage(String json) {
        if (out != null) out.println(json);
    }
}
