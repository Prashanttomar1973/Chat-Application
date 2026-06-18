package com.chat.model;

public class Message {
    public enum Type {
        LOGIN, REGISTER, CHAT, ERROR, SUCCESS, HISTORY, USERS, GET_HISTORY, LOGOUT
    }

    private Type type;
    private String sender;
    private String receiver; // null for group
    private String content;
    private boolean isGroup;

    public Message(Type type, String sender, String content) {
        this.type = type;
        this.sender = sender;
        this.content = content;
    }

    // Getters and Setters
    public Type getType() { return type; }
    public void setType(Type type) { this.type = type; }
    public String getSender() { return sender; }
    public void setSender(String sender) { this.sender = sender; }
    public String getReceiver() { return receiver; }
    public void setReceiver(String receiver) { this.receiver = receiver; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public boolean isGroup() { return isGroup; }
    public void setGroup(boolean group) { isGroup = group; }
}
