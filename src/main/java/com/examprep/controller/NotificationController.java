package com.examprep.controller;

import com.examprep.model.Notification;
import com.examprep.model.User;
import com.examprep.repository.JsonDataStore;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Manages user in-app notifications.
 */
public class NotificationController {
    private final JsonDataStore store;

    public NotificationController(JsonDataStore store) {
        this.store = store;
    }

    public List<Notification> listForUser(User user) {
        store.getLock().readLock().lock();
        try {
            return store.getNotifications().stream()
                    .filter(n -> n.getUserId().equals(user.getId()))
                    .collect(Collectors.toList());
        } finally {
            store.getLock().readLock().unlock();
        }
    }

    public boolean markRead(String notificationId) {
        store.getLock().writeLock().lock();
        try {
            for (Notification n : store.getNotifications()) {
                if (n.getId().equals(notificationId)) {
                    n.markRead();
                    store.notifyObservers();
                    return true;
                }
            }
            return false;
        } finally {
            store.getLock().writeLock().unlock();
        }
    }
}