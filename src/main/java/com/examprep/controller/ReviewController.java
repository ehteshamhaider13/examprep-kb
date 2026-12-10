package com.examprep.controller;

import com.examprep.exception.InvalidResourceStateException;
import com.examprep.exception.UnauthorizedAccessException;
import com.examprep.model.Enums.ResourceStatus;
import com.examprep.model.Enums.UserRole;
import com.examprep.model.Feedback;
import com.examprep.model.Notification;
import com.examprep.model.Resource;
import com.examprep.model.User;
import com.examprep.repository.JsonDataStore;
import java.util.List;
import java.util.logging.Logger;
import java.util.stream.Collectors;

/**
 * Handles administrative moderation of pending resources and user flag reports.
 */
public class ReviewController {
    private static final Logger LOGGER = Logger.getLogger(ReviewController.class.getName());
    private final JsonDataStore store;

    public ReviewController(JsonDataStore store) {
        this.store = store;
    }

    public List<Resource> listPending() {
        store.getLock().readLock().lock();
        try {
            return store.getResources().stream()
                    .filter(r -> r.getStatus() == ResourceStatus.PENDING)
                    .collect(Collectors.toList());
        } finally {
            store.getLock().readLock().unlock();
        }
    }

    public Resource decide(String resourceId, boolean approve, String reason, User admin)
            throws UnauthorizedAccessException, InvalidResourceStateException {
        store.getLock().writeLock().lock();
        try {
            Resource res = store.getResources().stream()
                    .filter(r -> r.getId().equals(resourceId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Resource not found."));
            if (approve) {
                res.approve(admin);
                store.getNotifications().add(new Notification(res.getUploaderId(), res.getId(),
                        "Approved: '" + res.getTitle() + "' is now live in the library."));
                LOGGER.info("Admin " + admin.getEmail() + " approved resource " + res.getId());
            } else {
                res.reject(admin, reason);
                store.getNotifications().add(new Notification(res.getUploaderId(), res.getId(),
                        "Rejected: '" + res.getTitle() + "' — Reason: " + reason));
                LOGGER.info("Admin " + admin.getEmail() + " rejected resource " + res.getId());
            }
            store.notifyObservers();
            return res;
        } finally {
            store.getLock().writeLock().unlock();
        }
    }

    public Resource archive(String resourceId, User admin)
            throws UnauthorizedAccessException, InvalidResourceStateException {
        store.getLock().writeLock().lock();
        try {
            Resource res = store.getResources().stream()
                    .filter(r -> r.getId().equals(resourceId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Resource not found."));
            res.archive(admin);
            store.notifyObservers();
            return res;
        } finally {
            store.getLock().writeLock().unlock();
        }
    }

    public List<Feedback> listOpenReports() {
        store.getLock().readLock().lock();
        try {
            return store.getFeedbacks().stream()
                    .filter(f -> !f.isResolved())
                    .collect(Collectors.toList());
        } finally {
            store.getLock().readLock().unlock();
        }
    }

    public int resolveReports(String resourceId, User admin) throws UnauthorizedAccessException {
        if (admin == null || !admin.can(UserRole.ADMIN)) {
            throw new UnauthorizedAccessException("Only Admins can resolve reports.");
        }
        store.getLock().writeLock().lock();
        try {
            int count = 0;
            for (Feedback f : store.getFeedbacks()) {
                if (f.getResourceId().equals(resourceId) && !f.isResolved()) {
                    f.resolve();
                    count++;
                }
            }
            if (count > 0) {
                store.notifyObservers();
            }
            return count;
        } finally {
            store.getLock().writeLock().unlock();
        }
    }
}