package com.examprep.controller;

import com.examprep.exception.ResourceValidationException;
import com.examprep.exception.UnauthorizedAccessException;
import com.examprep.model.Enums.UserRole;
import com.examprep.model.User;
import com.examprep.repository.JsonDataStore;
import java.util.logging.Logger;

/**
 * Handles user registration, authentication, and role-based authorization checks.
 */
public class AuthController {
    private static final Logger LOGGER = Logger.getLogger(AuthController.class.getName());
    private final JsonDataStore store;
    private User currentUser;

    public AuthController(JsonDataStore store) {
        this.store = store;
    }

    public static final int MIN_PASSWORD_LENGTH = 6;

    public User register(String name, String email, String plainPassword, UserRole role)
            throws ResourceValidationException {
        if (plainPassword == null || plainPassword.length() < MIN_PASSWORD_LENGTH) {
            throw new ResourceValidationException("Password must be at least 6 characters.");
        }
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase();
        store.getLock().writeLock().lock();
        try {
            boolean exists = store.getUsers().stream()
                    .anyMatch(u -> u.getEmail().equalsIgnoreCase(normalizedEmail));
            if (exists) {
                throw new ResourceValidationException("An account with this email already exists.");
            }
            User created = new User(name, normalizedEmail, JsonDataStore.hashPassword(plainPassword), role);
            created.verifyEmail();
            store.getUsers().add(created);
            store.saveNow();
            return created;
        } finally {
            store.getLock().writeLock().unlock();
        }
    }

    public User login(String email, String plainPassword) throws UnauthorizedAccessException {
        if (email == null || plainPassword == null) {
            throw new UnauthorizedAccessException("Email and password are required.");
        }
        store.getLock().readLock().lock();
        try {
            String hashed = JsonDataStore.hashPassword(plainPassword);
            User found = store.getUsers().stream()
                    .filter(u -> u.getEmail().equalsIgnoreCase(email.trim())
                            && u.getPasswordHash().equals(hashed))
                    .findFirst()
                    .orElseThrow(() -> new UnauthorizedAccessException("Invalid email or password."));
            if (found.isSuspended()) {
                throw new UnauthorizedAccessException("This account has been suspended by an Administrator.");
            }
            this.currentUser = found;
            LOGGER.info("User signed in: " + found.getEmail() + " (" + found.getRole() + ")");
            return found;
        } finally {
            store.getLock().readLock().unlock();
        }
    }

    public void logout() {
        if (currentUser != null) {
            LOGGER.info("User signed out: " + currentUser.getEmail());
            this.currentUser = null;
        }
    }

    public void requireRole(User user, UserRole requiredRole) throws UnauthorizedAccessException {
        if (user == null || !user.can(requiredRole)) {
            throw new UnauthorizedAccessException("Access denied: requires " + requiredRole + " privileges.");
        }
    }

    public User getCurrentUser() {
        return currentUser;
    }
}