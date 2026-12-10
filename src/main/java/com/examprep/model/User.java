package com.examprep.model;

import com.examprep.model.Enums.UserRole;
import java.time.Instant;
import java.util.UUID;

/**
 * Represents a platform user (Viewer, Contributor, or Admin).
 */
public final class User {
    private final String id;
    private String name;
    private final String email;
    private String passwordHash;
    private UserRole role;
    private boolean suspended;
    private boolean emailVerified;
    private int sessionVersion;
    private final String createdAt;

    /**
     * Constructs a new User.
     * Precondition: name, email, and passwordHash must be non-null and non-blank.
     * Postcondition: User is initialized with a valid UUID and active state.
     * Invariant: id and email are immutable; sessionVersion >= 1.
     */
    public User(String name, String email, String passwordHash, UserRole role) {
        if (name == null || name.isBlank() || email == null || email.isBlank()
                || passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("User name, email, and passwordHash are required.");
        }
        this.id = UUID.randomUUID().toString();
        this.name = name.trim();
        this.email = email.trim().toLowerCase();
        this.passwordHash = passwordHash;
        this.role = role != null ? role : UserRole.VIEWER;
        this.suspended = false;
        this.emailVerified = true;
        this.sessionVersion = 1;
        this.createdAt = Instant.now().toString();
    }

    public User changeProfile(String newName) {
        if (newName == null || newName.isBlank()) {
            throw new IllegalArgumentException("Name cannot be blank.");
        }
        this.name = newName.trim();
        return this;
    }

    public boolean verifyEmail() {
        this.emailVerified = true;
        return true;
    }

    public boolean changePassword(String newHash) {
        if (newHash == null || newHash.isBlank()) {
            throw new IllegalArgumentException("Password hash cannot be blank.");
        }
        this.passwordHash = newHash;
        this.sessionVersion++;
        return true;
    }

    public boolean can(UserRole requiredRole) {
        if (suspended) {
            return false;
        }
        if (requiredRole == UserRole.VIEWER) {
            return true;
        }
        if (requiredRole == UserRole.CONTRIBUTOR) {
            return role == UserRole.CONTRIBUTOR || role == UserRole.ADMIN;
        }
        return role == UserRole.ADMIN;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public UserRole getRole() { return role; }
    public void setRole(UserRole role) { this.role = role; this.sessionVersion++; }
    public boolean isSuspended() { return suspended; }
    public void setSuspended(boolean suspended) { this.suspended = suspended; this.sessionVersion++; }
    public boolean isEmailVerified() { return emailVerified; }
    public int getSessionVersion() { return sessionVersion; }
    public String getCreatedAt() { return createdAt; }
}