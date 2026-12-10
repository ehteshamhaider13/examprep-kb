package com.examprep.model;

import java.time.Instant;
import java.util.UUID;

/**
 * In-app notification alert delivered to a User.
 */
public final class Notification {
    private final String id;
    private final String userId;
    private final String resourceId;
    private final String message;
    private boolean read;
    private final String createdAt;

    public Notification(String userId, String resourceId, String message) {
        if (userId == null || message == null || message.isBlank()) {
            throw new IllegalArgumentException("userId and message are required.");
        }
        this.id = UUID.randomUUID().toString();
        this.userId = userId;
        this.resourceId = resourceId;
        this.message = message.trim();
        this.read = false;
        this.createdAt = Instant.now().toString();
    }

    public boolean markRead() {
        this.read = true;
        return true;
    }

    public String getId() { return id; }
    public String getUserId() { return userId; }
    public String getResourceId() { return resourceId; }
    public String getMessage() { return message; }
    public boolean isRead() { return read; }
    public String getCreatedAt() { return createdAt; }
}