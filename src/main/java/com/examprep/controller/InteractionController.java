package com.examprep.controller;

import com.examprep.exception.InvalidResourceStateException;
import com.examprep.exception.UnauthorizedAccessException;
import com.examprep.model.Enums.FeedbackKind;
import com.examprep.model.Enums.ResourceStatus;
import com.examprep.model.Feedback;
import com.examprep.model.Notification;
import com.examprep.model.Rating;
import com.examprep.model.Resource;
import com.examprep.model.User;
import com.examprep.repository.JsonDataStore;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * Manages user ratings (1-5 stars) and helpful/inaccurate/outdated feedback reports.
 */
public class InteractionController {
    private static final Logger LOGGER = Logger.getLogger(InteractionController.class.getName());
    private final JsonDataStore store;

    public InteractionController(JsonDataStore store) {
        this.store = store;
    }

    public double rate(String resourceId, int stars, User user)
            throws UnauthorizedAccessException, InvalidResourceStateException {
        if (user == null || user.isSuspended()) {
            throw new UnauthorizedAccessException("Active user session required to rate.");
        }
        store.getLock().writeLock().lock();
        try {
            Resource res = store.getResources().stream()
                    .filter(r -> r.getId().equals(resourceId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Resource not found."));
            if (res.getStatus() != ResourceStatus.APPROVED) {
                throw new InvalidResourceStateException("Only APPROVED resources can be rated.");
            }
            Optional<Rating> existing = store.getRatings().stream()
                    .filter(r -> r.getResourceId().equals(resourceId) && r.getUserId().equals(user.getId()))
                    .findFirst();
            if (existing.isPresent()) {
                existing.get().setStars(stars);
            } else {
                store.getRatings().add(new Rating(resourceId, user.getId(), stars));
            }
            store.notifyObservers();
            LOGGER.info("User " + user.getEmail() + " rated resource " + resourceId + " -> " + stars + " stars");
            return store.getRatings().stream()
                    .filter(r -> r.getResourceId().equals(resourceId))
                    .mapToInt(Rating::getStars)
                    .average()
                    .orElse(stars);
        } finally {
            store.getLock().writeLock().unlock();
        }
    }

    public Feedback giveFeedback(String resourceId, FeedbackKind kind, String reason, User user)
            throws UnauthorizedAccessException {
        if (user == null || user.isSuspended()) {
            throw new UnauthorizedAccessException("Active user session required.");
        }
        store.getLock().writeLock().lock();
        try {
            Resource res = store.getResources().stream()
                    .filter(r -> r.getId().equals(resourceId))
                    .findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Resource not found."));
            Feedback fb = store.getFeedbacks().stream()
                    .filter(f -> f.getResourceId().equals(resourceId) && f.getUserId().equals(user.getId()))
                    .findFirst()
                    .map(existing -> existing.update(kind, reason))
                    .orElseGet(() -> {
                        Feedback created = new Feedback(resourceId, user.getId(), kind, reason);
                        store.getFeedbacks().add(created);
                        return created;
                    });
            if (kind != FeedbackKind.HELPFUL) {
                store.getNotifications().add(new Notification(res.getUploaderId(), resourceId,
                        "Flagged (" + kind + ") on '" + res.getTitle() + "': " + reason));
            }
            store.notifyObservers();
            return fb;
        } finally {
            store.getLock().writeLock().unlock();
        }
    }
}