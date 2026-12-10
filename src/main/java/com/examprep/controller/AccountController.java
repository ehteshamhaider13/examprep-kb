package com.examprep.controller;

import com.examprep.exception.UnauthorizedAccessException;
import com.examprep.model.User;
import com.examprep.repository.JsonDataStore;

/**
 * Handles user profile updates and password changes.
 */
public class AccountController {
    private final JsonDataStore store;

    public AccountController(JsonDataStore store) {
        this.store = store;
    }

    public static final int MIN_PASSWORD_LENGTH = 6;

    public User updateProfile(User user, String newName) throws UnauthorizedAccessException {
        if (user == null) {
            throw new UnauthorizedAccessException("Sign in to update profile.");
        }
        store.getLock().writeLock().lock();
        try {
            user.changeProfile(newName);
            store.saveNow();
            return user;
        } finally {
            store.getLock().writeLock().unlock();
        }
    }

    public boolean changePassword(User user, String currentPlain, String newPlain)
            throws UnauthorizedAccessException {
        if (user == null) {
            throw new UnauthorizedAccessException("Sign in to change password.");
        }
        if (newPlain == null || newPlain.length() < MIN_PASSWORD_LENGTH) {
            throw new IllegalArgumentException("New password must be at least 6 characters.");
        }
        String currentHash = JsonDataStore.hashPassword(currentPlain);
        if (!user.getPasswordHash().equals(currentHash)) {
            throw new UnauthorizedAccessException("Current password is incorrect.");
        }
        store.getLock().writeLock().lock();
        try {
            user.changePassword(JsonDataStore.hashPassword(newPlain));
            store.saveNow();
            return true;
        } finally {
            store.getLock().writeLock().unlock();
        }
    }
        }
    
