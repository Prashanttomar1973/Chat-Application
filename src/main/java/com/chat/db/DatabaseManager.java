package com.chat.db;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseManager {
    private static final String URL = "jdbc:mysql://localhost:3306/chat_app?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String USER = "root";
    private static final String PASSWORD = "Tomar57DB719"; 

    private static DatabaseManager instance;
    private Connection connection;

    private DatabaseManager() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            connection = DriverManager.getConnection(URL, USER, PASSWORD);
            System.out.println("Connected to MySQL database successfully.");
            createTables();
        } catch (Exception e) {
            System.err.println("FAILED to connect to MySQL database: " + e.getMessage());
        }
    }

    private void createTables() {
        try (Statement stmt = connection.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "username VARCHAR(50) UNIQUE NOT NULL, " +
                    "password VARCHAR(255) NOT NULL, " +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            stmt.execute("CREATE TABLE IF NOT EXISTS messages (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY, " +
                    "sender_id INT NOT NULL, " +
                    "receiver_id INT, " +
                    "is_group BOOLEAN DEFAULT FALSE, " +
                    "content TEXT NOT NULL, " +
                    "timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                    "FOREIGN KEY (sender_id) REFERENCES users(id))");
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static synchronized DatabaseManager getInstance() {
        if (instance == null) {
            instance = new DatabaseManager();
        }
        return instance;
    }

    private boolean isConnected() {
        try {
            return connection != null && !connection.isClosed();
        } catch (SQLException e) {
            return false;
        }
    }

    public boolean registerUser(String username, String password) {
        if (!isConnected()) return false;
        String query = "INSERT INTO users (username, password) VALUES (?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            return false;
        }
    }

    public Integer authenticateUser(String username, String password) {
        if (!isConnected()) return null;
        String query = "SELECT id FROM users WHERE username = ? AND password = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, username);
            pstmt.setString(2, password);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return rs.getInt("id");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public void saveMessage(int senderId, Integer receiverId, boolean isGroup, String content) {
        if (!isConnected() || content == null || content.trim().isEmpty()) return;
        String query = "INSERT INTO messages (sender_id, receiver_id, is_group, content) VALUES (?, ?, ?, ?)";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setInt(1, senderId);
            if (receiverId != null) pstmt.setInt(2, receiverId);
            else pstmt.setNull(2, Types.INTEGER);
            pstmt.setBoolean(3, isGroup);
            pstmt.setString(4, content.trim());
            pstmt.executeUpdate();
            System.out.println("[DB] Saved message senderId=" + senderId + " receiverId=" + receiverId + " isGroup=" + isGroup);
        } catch (SQLException e) {
            System.err.println("[DB] Failed to save message: " + e.getMessage());
        }
    }

    public Integer getUserIdByUsername(String username) {
        if (!isConnected()) return null;
        String query = "SELECT id FROM users WHERE username = ?";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setString(1, username);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) return rs.getInt("id");
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    public List<String> getChatHistory() {
        List<String> history = new ArrayList<>();
        if (!isConnected()) return history;
        String query = "SELECT u.username, m.content FROM messages m " +
                       "JOIN users u ON m.sender_id = u.id " +
                       "WHERE m.is_group = TRUE AND m.content IS NOT NULL AND m.content != '' " +
                       "ORDER BY m.timestamp ASC LIMIT 100";
        try (Statement stmt = connection.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                history.add(rs.getString("username") + "||" + rs.getString("content"));
            }
        } catch (SQLException e) {
            System.err.println("[DB] Failed to fetch group history: " + e.getMessage());
        }
        return history;
    }

    public List<String> getPrivateHistory(int user1Id, int user2Id) {
        List<String> history = new ArrayList<>();
        if (!isConnected()) return history;
        // Get messages in both directions between the two users
        String query = "SELECT u.username, m.content FROM messages m " +
                       "JOIN users u ON m.sender_id = u.id " +
                       "WHERE m.is_group = FALSE AND m.content IS NOT NULL " +
                       "AND ((m.sender_id = ? AND m.receiver_id = ?) OR (m.sender_id = ? AND m.receiver_id = ?)) " +
                       "ORDER BY m.timestamp ASC LIMIT 100";
        try (PreparedStatement pstmt = connection.prepareStatement(query)) {
            pstmt.setInt(1, user1Id);
            pstmt.setInt(2, user2Id);
            pstmt.setInt(3, user2Id);
            pstmt.setInt(4, user1Id);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                history.add(rs.getString("username") + "||" + rs.getString("content"));
            }
        } catch (SQLException e) {
            System.err.println("[DB] Failed to fetch private history: " + e.getMessage());
        }
        return history;
    }
}
