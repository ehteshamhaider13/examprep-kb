package com.examprep.model;

import com.examprep.model.Enums.FeedbackKind;
import java.time.Instant;
import java.util.UUID;

/**
 * User feedback or content flag report on a Resource.
 */
public final class Feedback {
    private final String id;
    private final String resourceId;
    private final String userId;
    private FeedbackKind kind;
    private String reason;
    private boolean resolved;
    private final String createdAt;

    public Feedback(String resourceId, String userId, FeedbackKind kind, String reason) {
        if (resourceId == null || userId == null || kind == null) {
            throw new IllegalArgumentException("resourceId, userId, and kind are required.");
        }
        this.id = UUID.randomUUID().toString();
        this.resourceId = resourceId;
        this.userId = userId;
        this.kind = kind;
        this.reason = reason != null ? reason.trim() : "";
        this.resolved = false;
        this.createdAt = Instant.now().toString();
    }

    public Feedback update(FeedbackKind kind, String reason) {
        if (kind != null) {
            this.kind = kind;
        }
        if (reason != null) {
            this.reason = reason.trim();
        }
        this.resolved = false;
        return this;
    }

    public boolean resolve() {
        this.resolved = true;
        return true;
    }

    public String getId() { return id; }
    public String getResourceId() { return resourceId; }
    public String getUserId() { return userId; }
    public FeedbackKind getKind() { return kind; }
    public String getReason() { return reason; }
    public boolean isResolved() { return resolved; }
    public String getCreatedAt() { return createdAt; }
}