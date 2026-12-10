package com.examprep.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Peer 1-to-5 star rating submitted by a user on an approved Resource.
 */
public final class Rating {
    private final String id;
    private final String resourceId;
    private final String userId;
    private int stars;
    private String updatedAt;

    public Rating(String resourceId, String userId, int stars) {
        if (resourceId == null || userId == null) {
            throw new IllegalArgumentException("resourceId and userId are required.");
        }
        this.id = UUID.randomUUID().toString();
        this.resourceId = resourceId;
        this.userId = userId;
        setStars(stars);
    }

    public Rating setStars(int value) {
        if (value < 1 || value > 5) {
            throw new IllegalArgumentException("Rating stars must be between 1 and 5.");
        }
        this.stars = value;
        this.updatedAt = Instant.now().toString();
        return this;
    }

    public String getId() { return id; }
    public String getResourceId() { return resourceId; }
    public String getUserId() { return userId; }
    public int getStars() { return stars; }
    public String getUpdatedAt() { return updatedAt; }
}