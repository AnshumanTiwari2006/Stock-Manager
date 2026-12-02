package com.stockman.model;

import java.sql.Timestamp;

public class Notification {
    private int id;
    private int userId;
    private String title;
    private String message;
    private String type;
    private boolean read;
    private String link;
    private Timestamp createdAt;

    public Notification() {
        this.type = "info";
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getUserId() { return userId; }
    public void setUserId(int userId) { this.userId = userId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }

    public String getLink() { return link; }
    public void setLink(String link) { this.link = link; }

    public Timestamp getCreatedAt() { return createdAt; }
    public void setCreatedAt(Timestamp createdAt) { this.createdAt = createdAt; }

    /** Returns CSS class based on notification type. */
    public String getTypeClass() {
        if (type == null) return "notif-info";
        switch (type) {
            case "success": return "notif-success";
            case "warning": return "notif-warning";
            case "error":   return "notif-danger";
            default:        return "notif-info";
        }
    }
}
